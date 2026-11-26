import { useState } from "react";
import api, { getErrorMessage, TOKEN_KEY } from "../api/client";

export default function LoginPage({ onLogin }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();

    if (loading) {
      return;
    }

    setError("");
    setLoading(true);

    try {
      const response = await api.post("/auth/login", {
        email: email.trim(),
        password,
      });

      const token = response.data.accessToken ?? response.data.token;

      if (!token) {
        throw new Error("Login response did not contain a token.");
      }

      sessionStorage.setItem(TOKEN_KEY, token);

      const profileResponse = await api.get("/auth/me");
      const user = profileResponse.data.user ?? profileResponse.data;

      if (!user.email || !user.role) {
        throw new Error("Profile response is missing email or role.");
      }

      setPassword("");
      onLogin(user);
    } catch (requestError) {
      sessionStorage.removeItem(TOKEN_KEY);

      setError(
        requestError.isAxiosError
          ? getErrorMessage(requestError)
          : requestError.message
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="login-layout">
      <section className="login-intro">
        <p className="eyebrow">SMART BILLING</p>
        <h1>Your shop, organised.</h1>
        <p>
          Create customer bills, manage products, and understand your
          sales from one place.
        </p>
      </section>

      <section className="card login-card">
        <h2>Welcome back</h2>
        <p className="muted">Sign in with your shop account.</p>

        <form onSubmit={handleSubmit} className="form-stack">
          <label htmlFor="email">Email address</label>
          <input
            id="email"
            type="email"
            autoComplete="username"
            placeholder="you@example.com"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            disabled={loading}
            required
          />

          <label htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            disabled={loading}
            required
          />

          {error && (
            <p className="error-message" role="alert">
              {error}
            </p>
          )}

          <button type="submit" disabled={loading}>
            {loading ? "Signing in..." : "Sign in"}
          </button>
        </form>
      </section>
    </main>
  );
}