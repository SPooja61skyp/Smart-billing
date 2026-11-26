import { useState } from "react";
import api, { getErrorMessage } from "../api/client";
import BillCheckout from "../components/BillCheckout";
import BarcodeScanner from "../components/BarcodeScanner";
const money = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});

function roundMoney(value) {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

export default function BillingPage({ user }) {
  const [search, setSearch] = useState("");
  const [products, setProducts] = useState([]);
  const [searched, setSearched] = useState(false);
  const [searching, setSearching] = useState(false);

  const [cart, setCart] = useState([]);
  const [discountInput, setDiscountInput] = useState("0");
  const [error, setError] = useState("");
  const [checkoutLocked, setCheckoutLocked] = useState(false);
  const [showScanner, setShowScanner] = useState(false);

  const discountPercent = Number(discountInput);

  const validDiscount =
    discountInput.trim() !== "" &&
    Number.isFinite(discountPercent) &&
    discountPercent >= 0 &&
    discountPercent <= 100 &&
    /^\d+(\.\d{1,2})?$/.test(discountInput);

  const appliedDiscount = validDiscount ? discountPercent : 0;

  // Display estimates only. The backend calculates the final bill.
  const lines = cart.map((item) => {
    const subtotal = roundMoney(Number(item.price) * item.quantity);

    const discount = roundMoney(
      (subtotal * appliedDiscount) / 100
    );

    const taxableAmount = roundMoney(subtotal - discount);

    const gst = roundMoney(
      (taxableAmount * Number(item.gstPercent)) / 100
    );

    return {
      ...item,
      subtotal,
      discount,
      gst,
      total: roundMoney(taxableAmount + gst),
    };
  });

  const totals = lines.reduce(
    (result, item) => ({
      subtotal: roundMoney(result.subtotal + item.subtotal),
      discount: roundMoney(result.discount + item.discount),
      gst: roundMoney(result.gst + item.gst),
      grandTotal: roundMoney(result.grandTotal + item.total),
    }),
    {
      subtotal: 0,
      discount: 0,
      gst: 0,
      grandTotal: 0,
    }
  );

  async function searchProducts(event) {
    event.preventDefault();

    if (searching || checkoutLocked) {
      return;
    }

    setSearching(true);
    setError("");
    setProducts([]);
    setSearched(false);

    try {
      const response = await api.get("/products", {
        params: {
          query: search.trim(),
          page: 0,
          size: 20,
        },
      });

      const rows = response.data.content ?? response.data.items;

      if (!Array.isArray(rows)) {
        throw new Error("Unexpected product response.");
      }

      setProducts(rows);
      setSearched(true);
    } catch (requestError) {
      setError(
        requestError.isAxiosError
          ? getErrorMessage(requestError)
          : requestError.message
      );
    } finally {
      setSearching(false);
    }
  }

  function addToCart(product) {
    if (checkoutLocked) {
      return;
    }

    setError("");

    const existing = cart.find((item) => item.id === product.id);
    const nextQuantity = existing ? existing.quantity + 1 : 1;

    if (nextQuantity > product.stockQty) {
      setError(`Insufficient stock for "${product.name}".`);
      return;
    }

    if (nextQuantity > 10000) {
      setError("Quantity cannot exceed 10,000 per product.");
      return;
    }

    if (!existing && cart.length >= 100) {
      setError("A bill can contain at most 100 different products.");
      return;
    }

    if (existing) {
      setCart((previous) =>
        previous.map((item) =>
          item.id === product.id
            ? { ...product, quantity: nextQuantity }
            : item
        )
      );
    } else {
      setCart((previous) => [
        ...previous,
        { ...product, quantity: 1 },
      ]);
    }
  }

  function changeQuantity(productId, value) {
    if (checkoutLocked) {
      return;
    }

    const quantity = Number(value);
    const product = cart.find((item) => item.id === productId);

    if (!product) {
      return;
    }

    if (!Number.isInteger(quantity) || quantity < 1) {
      setError("Quantity must be a whole number of at least 1.");
      return;
    }

    const maximumQuantity = Math.min(product.stockQty, 10000);

    if (quantity > maximumQuantity) {
      setError(
        `Maximum quantity for "${product.name}" is ${maximumQuantity}.`
      );
      return;
    }

    setError("");

    setCart((previous) =>
      previous.map((item) =>
        item.id === productId ? { ...item, quantity } : item
      )
    );
  }

  function removeFromCart(productId) {
    if (checkoutLocked) {
      return;
    }

    setError("");

    setCart((previous) =>
      previous.filter((item) => item.id !== productId)
    );
  }

  function clearCart() {
    if (checkoutLocked) {
      return;
    }

    if (!window.confirm("Remove all items from this cart?")) {
      return;
    }

    setCart([]);
    setDiscountInput("0");
    setError("");
  }

  function handleBillSaved() {
    setCart([]);
    setDiscountInput("0");
    setProducts([]);
    setSearched(false);
    setSearch("");
    setError("");
    setShowScanner(false);
  }

  return (
    <section>
      <fieldset
        className="billing-cart-fields"
        disabled={checkoutLocked}
      >
        <p className="eyebrow">CHECKOUT</p>
        <h1 className="section-title">Billing</h1>

        <p className="muted">
          Search for products and add them to the customer's cart.
        </p>

        {error && (
          <p className="error-message product-notice" role="alert">
            {error}
          </p>
        )}

        <section className="card billing-section">
          <div className="products-heading">
  <h2>Find products</h2>

  <button
    type="button"
    className="secondary-button"
    disabled={searching}
    onClick={() => setShowScanner((previous) => !previous)}
  >
    {showScanner ? "Close scanner" : "Scan barcode"}
  </button>
</div>

{showScanner && !checkoutLocked && (
  <BarcodeScanner onDetected={setSearch} />
)}

          <form className="product-search" onSubmit={searchProducts}>
            <div className="search-field">
              <label htmlFor="billing-search">
                Product name or barcode
              </label>

              <input
                id="billing-search"
                type="search"
                placeholder="Enter a product name or barcode"
                value={search}
                maxLength={150}
                onChange={(event) => setSearch(event.target.value)}
                disabled={searching}
              />
            </div>

            <button type="submit" disabled={searching}>
              {searching ? "Searching..." : "Search"}
            </button>
          </form>

          {searched && products.length === 0 && (
            <p className="empty-state">
              No matching products found.
            </p>
          )}

          {products.length > 0 && (
            <>
              <p className="muted">
                Showing up to 20 matches. Refine your search if needed.
              </p>

              <div className="table-scroll">
                <table className="products-table">
                  <thead>
                    <tr>
                      <th scope="col">Product</th>
                      <th scope="col">Barcode</th>
                      <th scope="col">Price</th>
                      <th scope="col">Available</th>
                      <th scope="col">Action</th>
                    </tr>
                  </thead>

                  <tbody>
                    {products.map((product) => (
                      <tr key={product.id}>
                        <td>{product.name}</td>
                        <td>{product.barcode}</td>
                        <td>{money.format(product.price)}</td>
                        <td>{product.stockQty}</td>

                        <td>
                          <button
                            type="button"
                            disabled={product.stockQty <= 0}
                            onClick={() => addToCart(product)}
                            aria-label={`Add ${product.name} to cart`}
                          >
                            {product.stockQty <= 0
                              ? "Out of stock"
                              : "Add"}
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </section>

        <section className="card billing-section">
          <div className="products-heading">
            <h2>Customer cart</h2>

            <button
              type="button"
              className="secondary-button"
              disabled={cart.length === 0}
              onClick={clearCart}
            >
              Clear cart
            </button>
          </div>

          {cart.length === 0 ? (
            <p className="empty-state">
              The cart is empty. Search for a product and click Add.
            </p>
          ) : (
            <>
              <div className="table-scroll">
                <table className="products-table">
                  <thead>
                    <tr>
                      <th scope="col">Product</th>
                      <th scope="col">Price</th>
                      <th scope="col">Quantity</th>
                      <th scope="col">GST</th>
                      <th scope="col">Estimated total</th>
                      <th scope="col">Action</th>
                    </tr>
                  </thead>

                  <tbody>
                    {lines.map((item) => (
                      <tr key={item.id}>
                        <td>{item.name}</td>
                        <td>{money.format(item.price)}</td>

                        <td>
                          <input
                            className="quantity-input"
                            type="number"
                            min="1"
                            max={Math.min(item.stockQty, 10000)}
                            step="1"
                            value={item.quantity}
                            aria-label={`Quantity for ${item.name}`}
                            onChange={(event) =>
                              changeQuantity(item.id, event.target.value)
                            }
                          />
                        </td>

                        <td>{item.gstPercent}%</td>
                        <td>{money.format(item.total)}</td>

                        <td>
                          <button
                            type="button"
                            className="danger-button"
                            onClick={() => removeFromCart(item.id)}
                            aria-label={`Remove ${item.name} from cart`}
                          >
                            Remove
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="billing-summary">
                <div className="form-field">
                  <label htmlFor="billing-discount">
                    Discount percentage
                  </label>

                  <input
                    id="billing-discount"
                    type="number"
                    min="0"
                    max="100"
                    step="0.01"
                    value={discountInput}
                    onChange={(event) =>
                      setDiscountInput(event.target.value)
                    }
                    aria-invalid={!validDiscount}
                    aria-describedby={
                      validDiscount ? undefined : "discount-error"
                    }
                  />
                </div>

                {!validDiscount && (
                  <p
                    id="discount-error"
                    className="error-message"
                    role="alert"
                  >
                    Enter 0–100 with at most two decimal places.
                    The preview currently uses 0%.
                  </p>
                )}

                <dl className="bill-totals">
                  <dt>Subtotal</dt>
                  <dd>{money.format(totals.subtotal)}</dd>

                  <dt>Discount</dt>
                  <dd>−{money.format(totals.discount)}</dd>

                  <dt>GST</dt>
                  <dd>{money.format(totals.gst)}</dd>

                  <dt className="grand-total">
                    Estimated total
                  </dt>
                  <dd className="grand-total">
                    {money.format(totals.grandTotal)}
                  </dd>
                </dl>

                <p className="muted">
                  This is a preview. Final prices, tax, and stock
                  will be checked by the server when the bill is saved.
                </p>
              </div>
            </>
          )}
        </section>
      </fieldset>

      <BillCheckout
        cart={cart}
        discountInput={discountInput}
        validDiscount={validDiscount}
        user={user}
        onLocked={setCheckoutLocked}
        onSaved={handleBillSaved}
      />
    </section>
  );
}