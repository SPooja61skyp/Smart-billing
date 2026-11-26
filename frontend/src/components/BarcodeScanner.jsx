import { useEffect, useId, useRef, useState } from "react";
import {
  Html5QrcodeScanner,
  Html5QrcodeScannerState,
  Html5QrcodeScanType,
  Html5QrcodeSupportedFormats,
} from "html5-qrcode";

export default function BarcodeScanner({ onDetected }) {
  const reactId = useId();
  const readerId = `barcode-reader-${reactId.replace(/[^a-zA-Z0-9]/g, "")}`;

  const scannerRef = useRef(null);
  const detectedRef = useRef(false);
  const onDetectedRef = useRef(onDetected);
  const lifecycleRef = useRef(Promise.resolve());

  const [barcode, setBarcode] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    onDetectedRef.current = onDetected;
  }, [onDetected]);

  useEffect(() => {
    let cancelled = false;
    let scanner = null;

    // Finish the previous cleanup before creating another scanner.
    lifecycleRef.current = lifecycleRef.current
      .then(() => {
        if (cancelled) {
          return;
        }

        scanner = new Html5QrcodeScanner(
          readerId,
          {
            fps: 10,
            rememberLastUsedCamera: false,
            supportedScanTypes: [
              Html5QrcodeScanType.SCAN_TYPE_CAMERA,
            ],
            formatsToSupport: [
              Html5QrcodeSupportedFormats.EAN_13,
              Html5QrcodeSupportedFormats.EAN_8,
              Html5QrcodeSupportedFormats.UPC_A,
              Html5QrcodeSupportedFormats.UPC_E,
              Html5QrcodeSupportedFormats.CODE_128,
              Html5QrcodeSupportedFormats.CODE_39,
              Html5QrcodeSupportedFormats.ITF,
            ],
          },
          false
        );

        scannerRef.current = scanner;

        scanner.render(
          (decodedText) => {
            if (cancelled || detectedRef.current) {
              return;
            }

            const value = decodedText.trim();

            if (!value) {
              return;
            }

            detectedRef.current = true;

            if (
              scanner.getState() ===
              Html5QrcodeScannerState.SCANNING
            ) {
              scanner.pause(true);
            }

            setBarcode(value);
            setError("");
            onDetectedRef.current(value);
          },
          () => {
            // Frames without a readable barcode are normal.
          }
        );
      })
      .catch(() => {
        if (!cancelled) {
          setError(
            "Unable to initialise the scanner. Close it and try again."
          );
        }
      });

    return () => {
      cancelled = true;

      lifecycleRef.current = lifecycleRef.current
        .then(async () => {
          if (scanner) {
            await scanner.clear();
          }
        })
        .catch((cleanupError) => {
          console.error("Scanner cleanup failed:", cleanupError);
        })
        .finally(() => {
          if (scannerRef.current === scanner) {
            scannerRef.current = null;
          }
        });
    };
  }, [readerId]);

  function scanAgain() {
    const scanner = scannerRef.current;

    if (!scanner) {
      return;
    }

    try {
      setError("");
      setBarcode("");
      detectedRef.current = false;

      if (
        scanner.getState() === Html5QrcodeScannerState.PAUSED
      ) {
        scanner.resume();
      }
    } catch {
      detectedRef.current = true;

      setError(
        "Unable to resume scanning. Close the scanner and open it again."
      );
    }
  }

  return (
    <section className="barcode-scanner">
      <h3>Scan a product barcode</h3>

      <p className="muted">
        Allow camera access, then hold the complete barcode in front
        of the camera.
      </p>

      <div id={readerId} />

      {barcode && (
        <div className="scan-result">
          <p role="status">
            Barcode detected: <strong>{barcode}</strong>
          </p>

          <p className="muted">
            The search box has been filled. Click Search below to
            find the product.
          </p>

          <button
            type="button"
            className="secondary-button"
            onClick={scanAgain}
          >
            Scan another barcode
          </button>
        </div>
      )}

      {error && (
        <p className="error-message" role="alert">
          {error}
        </p>
      )}
    </section>
  );
}