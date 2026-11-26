import { useEffect, useState } from "react";
import api, { getErrorMessage } from "../api/client";
import ProductForm from "../components/ProductForm";

const PAGE_SIZE = 10;

const currencyFormatter = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});

export default function ProductsPage() {
  const [searchInput, setSearchInput] = useState("");

  const [request, setRequest] = useState({
    query: "",
    page: 0,
    refresh: 0,
  });

  const [products, setProducts] = useState([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [actionError, setActionError] = useState("");
  const [success, setSuccess] = useState("");

  const [editor, setEditor] = useState(null);
  const [deletingId, setDeletingId] = useState(null);

  const controlsDisabled =
    loading || editor !== null || deletingId !== null;

  useEffect(() => {
    const controller = new AbortController();
    let active = true;

    async function loadProducts() {
      try {
        const response = await api.get("/products", {
          params: {
            query: request.query,
            page: request.page,
            size: PAGE_SIZE,
          },
          signal: controller.signal,
        });

        const data = response.data;
        const rows = data.content ?? data.items;

        if (!Array.isArray(rows)) {
          throw new Error(
            "Unexpected product response. Expected a product list."
          );
        }

        if (active) {
          setProducts(rows);
          setTotalElements(data.totalElements);
          setTotalPages(data.totalPages);
        }
      } catch (error) {
        if (active && error.code !== "ERR_CANCELED") {
          setLoadError(
            error.isAxiosError ? getErrorMessage(error) : error.message
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadProducts();

    return () => {
      active = false;
      controller.abort();
    };
  }, [request]);

  function loadPage(query, page) {
    setLoading(true);
    setLoadError("");
    setProducts([]);

    setRequest((previous) => ({
      query,
      page,
      refresh: previous.refresh + 1,
    }));
  }

  function clearMessages() {
    setActionError("");
    setSuccess("");
  }

  function handleSearch(event) {
    event.preventDefault();
    clearMessages();
    loadPage(searchInput.trim(), 0);
  }

  function clearSearch() {
    clearMessages();
    setSearchInput("");
    loadPage("", 0);
  }

  function openCreateForm() {
    clearMessages();
    setEditor({ product: null });
  }

  function openEditForm(product) {
    clearMessages();
    setEditor({ product });
  }

  function handleSaved(message) {
    setEditor(null);
    setSuccess(message);
    setActionError("");

    // Show the full list because a renamed product may not match the search.
    setSearchInput("");
    loadPage("", 0);
  }

  async function deleteProduct(product) {
    if (controlsDisabled) {
      return;
    }

    if (product.stockQty !== 0) {
      setActionError(
        "A product with remaining stock cannot be deleted."
      );
      return;
    }

    const confirmed = window.confirm(
      `Delete "${product.name}" from the active product list?`
    );

    if (!confirmed) {
      return;
    }

    clearMessages();
    setDeletingId(product.id);

    try {
      await api.delete(`/products/${product.id}`);

      setSuccess(`"${product.name}" was deleted.`);
      loadPage(request.query, 0);
    } catch (error) {
      setActionError(getErrorMessage(error));
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <section>
      <div className="products-heading">
        <div>
          <p className="eyebrow">INVENTORY</p>
          <h1 className="section-title">Products</h1>
          <p className="muted">
            Manage product details and check available stock.
          </p>
        </div>

        <div className="button-row">
          <button
            type="button"
            onClick={openCreateForm}
            disabled={controlsDisabled}
          >
            Add product
          </button>

          <button
            type="button"
            className="secondary-button"
            disabled={controlsDisabled}
            onClick={() => {
              clearMessages();
              loadPage(request.query, request.page);
            }}
          >
            Refresh
          </button>
        </div>
      </div>

      {success && (
        <p className="success-message" role="status">
          {success}
        </p>
      )}

      {actionError && (
        <p className="error-message product-notice" role="alert">
          {actionError}
        </p>
      )}

      {editor !== null && (
        <ProductForm
          key={editor.product?.id ?? "new-product"}
          product={editor.product}
          onSaved={handleSaved}
          onCancel={() => setEditor(null)}
        />
      )}

      <section className="card">
        <form className="product-search" onSubmit={handleSearch}>
          <div className="search-field">
            <label htmlFor="product-search">
              Product name or barcode
            </label>

            <input
              id="product-search"
              type="search"
              placeholder="Example: Billing Demo A"
              maxLength={150}
              value={searchInput}
              onChange={(event) => setSearchInput(event.target.value)}
              disabled={controlsDisabled}
            />
          </div>

          <button type="submit" disabled={controlsDisabled}>
            Search
          </button>

          <button
            type="button"
            className="secondary-button"
            onClick={clearSearch}
            disabled={controlsDisabled}
          >
            Clear
          </button>
        </form>

        <p className="muted">
          Delete is available only for products with zero stock.
        </p>

        {loadError && (
          <p className="error-message" role="alert">
            {loadError}
          </p>
        )}

        {loading ? (
          <p className="muted" role="status">
            Loading products...
          </p>
        ) : loadError ? null : products.length === 0 ? (
          <p className="empty-state">
            No products found. Try a different name or barcode.
          </p>
        ) : (
          <div className="table-scroll">
            <table className="products-table">
              <caption className="sr-only">
                Products matching your search
              </caption>

              <thead>
                <tr>
                  <th scope="col">Product</th>
                  <th scope="col">Barcode</th>
                  <th scope="col">Price</th>
                  <th scope="col">GST</th>
                  <th scope="col">Stock</th>
                  <th scope="col">Min. stock</th>
                  <th scope="col">Status</th>
                  <th scope="col">Actions</th>
                </tr>
              </thead>

              <tbody>
                {products.map((product) => {
                  const outOfStock = product.stockQty === 0;
                  const lowStock =
                    product.stockQty <= product.minStock;

                  const status = outOfStock
                    ? "Out of stock"
                    : lowStock
                      ? "Low stock"
                      : "In stock";

                  const statusClass = outOfStock
                    ? "stock-out"
                    : lowStock
                      ? "stock-low"
                      : "stock-ok";

                  return (
                    <tr key={product.id}>
                      <td>{product.name}</td>
                      <td>{product.barcode}</td>

                      <td className="numeric-cell">
                        {currencyFormatter.format(product.price)}
                      </td>

                      <td className="numeric-cell">
                        {product.gstPercent}%
                      </td>

                      <td className="numeric-cell">
                        {product.stockQty}
                      </td>

                      <td className="numeric-cell">
                        {product.minStock}
                      </td>

                      <td>
                        <span className={`stock-badge ${statusClass}`}>
                          {status}
                        </span>
                      </td>

                      <td>
                        <div className="product-row-actions">
                          <button
                            type="button"
                            className="secondary-button"
                            disabled={controlsDisabled}
                            onClick={() => openEditForm(product)}
                            aria-label={`Edit ${product.name}`}
                          >
                            Edit
                          </button>

                          <button
                            type="button"
                            className="danger-button"
                            disabled={
                              controlsDisabled ||
                              product.stockQty !== 0
                            }
                            onClick={() => deleteProduct(product)}
                            aria-label={`Delete ${product.name}`}
                          >
                            {deletingId === product.id
                              ? "Deleting..."
                              : "Delete"}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}

        {!loading && !loadError && (
          <div className="pagination">
            <p className="muted">
              {totalElements} product(s)
              {totalPages > 0 &&
                ` · Page ${request.page + 1} of ${totalPages}`}
            </p>

            <div className="button-row">
              <button
                type="button"
                className="secondary-button"
                disabled={controlsDisabled || request.page === 0}
                onClick={() =>
                  loadPage(request.query, request.page - 1)
                }
              >
                Previous
              </button>

              <button
                type="button"
                className="secondary-button"
                disabled={
                  controlsDisabled ||
                  request.page + 1 >= totalPages
                }
                onClick={() =>
                  loadPage(request.query, request.page + 1)
                }
              >
                Next
              </button>
            </div>
          </div>
        )}
      </section>
    </section>
  );
}