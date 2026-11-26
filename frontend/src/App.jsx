import { useEffect, useState } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import api, { getErrorMessage, TOKEN_KEY } from "./api/client";
import HomePage from "./pages/HomePage";
import LoginPage from "./pages/LoginPage";

export default function App() {
  const [user, setUser] = useState(null);

  const [loading, setLoading] = useState(
    () => Boolean(sessionStorage.getItem(TOKEN_KEY))
  );

  const [startupError, setStartupError] = useState("");

  useEffect(() => {
    let active = true;

    function handleExpiredSession() {
      setUser(null);
      setStartupError("");
    }

    window.addEventListener("auth-expired", handleExpiredSession);

    async function restoreSession() {
      try {
        const response = await api.get("/auth/me");
        const profile = response.data.user ?? response.data;

        if (!profile.email || !profile.role) {
          throw new Error("Profile response is missing email or role.");
        }

        if (active) {
          setUser(profile);
        }
      } catch (error) {
        if (active && error.response?.status !== 401) {
          setStartupError(
            error.isAxiosError ? getErrorMessage(error) : error.message
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    if (sessionStorage.getItem(TOKEN_KEY)) {
      restoreSession();
    }

    return () => {
      active = false;
      window.removeEventListener("auth-expired", handleExpiredSession);
    };
  }, []);

  function logout() {
    sessionStorage.removeItem(TOKEN_KEY);
    setUser(null);
    setStartupError("");
  }

  if (loading) {
    return <main className="status-page">Checking your session...</main>;
  }

  if (startupError) {
    return (
      <main className="status-page">
        <section className="card">
          <h1>Unable to load your account</h1>
          <p role="alert">{startupError}</p>

          <div className="button-row">
            <button
              type="button"
              onClick={() => window.location.reload()}
            >
              Try again
            </button>

            <button
              type="button"
              className="secondary-button"
              onClick={logout}
            >
              Back to login
            </button>
          </div>
        </section>
      </main>
    );
  }

  return (
    <Routes>
      <Route
        path="/login"
        element={
          user ? (
            <Navigate to="/" replace />
          ) : (
            <LoginPage onLogin={setUser} />
          )
        }
      />

      <Route
        path="/"
        element={
          user ? (
            <HomePage user={user} onLogout={logout} />
          ) : (
            <Navigate to="/login" replace />
          )
        }
      />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}