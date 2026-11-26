import { useEffect, useRef, useState } from "react";
import api, { getErrorMessage } from "../api/client";

const money = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});

function readPendingRequest(key) {
  const saved = sessionStorage.getItem(key);
  return saved ? JSON.parse(saved) : null;
}

export default function BillCheckout({
  cart,
  discountInput,
  validDiscount,
  user,
  onLocked,
  onSaved,
}) {
  const storageKey = `pending-bill-${user.email}`;

  const [pending, setPending] = useState(
    () => readPendingRequest(storageKey)
  );

  const [savedBill, setSavedBill] = useState(null);
  const [saving, setSaving] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [error, setError] = useState("");

  const submissionInProgress = useRef(false);

  useEffect(() => {
    onLocked(pending !== null);
  }, [pending, onLocked]);

  function finishSave(bill) {
    sessionStorage.removeItem(storageKey);
    setPending(null);
    setSavedBill(bill);
    setError("");
    onSaved();
  }

  async function findSavedBill(requestId) {
    try {
      const response = await api.get(
        `/bills/by-request/${requestId}`
      );

      return response.data;
    } catch (lookupError) {
      if (lookupError.response?.status === 404) {
        return null;
      }

      throw lookupError;
    }
  }

  async function submitBill() {
    if (submissionInProgress.current) {
      return;
    }

    if (!pending && (cart.length === 0 || !validDiscount)) {
      setError("Add products and enter a valid discount.");
      return;
    }

    submissionInProgress.current = true;
    setSaving(true);
    setError("");

    let payload = pending;

    try {
      if (!payload) {
        payload = {
          requestId: crypto.randomUUID(),
          items: cart.map((item) => ({
            productId: item.id,
            quantity: item.quantity,
          })),
          discountPercent: discountInput,
        };

        // Keep the request ID if the server response is interrupted.
        sessionStorage.setItem(storageKey, JSON.stringify(payload));
        setPending(payload);
        setSavedBill(null);
      } else {
        const existingBill = await findSavedBill(payload.requestId);

        if (existingBill) {
          finishSave(existingBill);
          return;
        }
      }

      try {
        const response = await api.post("/bills", payload);
        finishSave(response.data);
      } catch (saveError) {
        let lookupCompleted = false;
        let existingBill = null;

        try {
          existingBill = await findSavedBill(payload.requestId);
          lookupCompleted = true;
        } catch {
          // Preserve the request until its outcome can be checked.
        }

        if (existingBill) {
          finishSave(existingBill);
          return;
        }

        const status = saveError.response?.status;

        const rejectedRequest =
          status === 400 ||
          status === 403 ||
          status === 404 ||
          status === 409 ||
          status === 422;

        if (lookupCompleted && rejectedRequest) {
          sessionStorage.removeItem(storageKey);
          setPending(null);
          setError(getErrorMessage(saveError));
        } else {
          setError(
            "The result could not be confirmed. Keep this request " +
            "and use Check / retry after the connection is restored."
          );
        }
      }
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      submissionInProgress.current = false;
      setSaving(false);
    }
  }

  async function downloadInvoice() {
    if (!savedBill || downloading) {
      return;
    }

    setDownloading(true);
    setError("");

    try {
      const response = await api.get(
        `/bills/${savedBill.id}/invoice`,
        { responseType: "blob" }
      );

      const url = URL.createObjectURL(response.data);
      const link = document.createElement("a");

      link.href = url;
      link.download = `invoice-${savedBill.id}.pdf`;

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (downloadError) {
      let message = getErrorMessage(downloadError);

      if (downloadError.response?.data instanceof Blob) {
        try {
          const text = await downloadError.response.data.text();
          const body = JSON.parse(text);
          message = body.message || message;
        } catch {
          // Keep the fallback message if the response is not JSON.
        }
      }

      setError(message);
    } finally {
      setDownloading(false);
    }
  }

  return (
    <section className="card billing-section">
      <h2>Save bill</h2>

      {error && (
        <p className="error-message product-notice" role="alert">
          {error}
        </p>
      )}

      {pending && (
        <p className="muted" role="status">
          A bill request is awaiting confirmation. Its products and
          discount are locked until the result is known.
        </p>
      )}

      {savedBill && (
        <div className="saved-bill">
          <p className="success-message" role="status">
            Bill #{savedBill.id} saved successfully.
          </p>

          <dl className="bill-totals">
            <dt>Subtotal</dt>
            <dd>{money.format(savedBill.subtotal)}</dd>

            <dt>Discount</dt>
            <dd>−{money.format(savedBill.discount)}</dd>

            <dt>GST</dt>
            <dd>{money.format(savedBill.gstTotal)}</dd>

            <dt className="grand-total">Final total</dt>
            <dd className="grand-total">
              {money.format(savedBill.grandTotal)}
            </dd>
          </dl>

          <button
            type="button"
            className="secondary-button"
            onClick={downloadInvoice}
            disabled={downloading || saving}
          >
            {downloading ? "Downloading..." : "Download invoice PDF"}
          </button>
        </div>
      )}

      {(pending || cart.length > 0) && (
        <div className="form-actions">
          <button
            type="button"
            onClick={submitBill}
            disabled={
              saving ||
              downloading ||
              (!pending && !validDiscount)
            }
          >
            {saving
              ? "Saving..."
              : pending
                ? "Check / retry"
                : "Save bill"}
          </button>
        </div>
      )}

      {!pending && !savedBill && cart.length === 0 && (
        <p className="muted">Add products to the cart first.</p>
      )}
    </section>
  );
}