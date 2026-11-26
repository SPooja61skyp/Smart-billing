import { useState } from "react";
import ProductsPage from "./ProductsPage";
import BillingPage from "./BillingPage";
import DashboardPage from "./DashboardPage";

export default function HomePage({ user, onLogout }) {
  const [activePage, setActivePage] = useState("account");

  const isAdmin = user.role === "ADMIN";

  function changePage(nextPage) {
    if (nextPage === activePage) {
      return;
    }

    if (
      activePage === "billing" &&
      !window.confirm(
        "Leave Billing? Any unsaved cart will be cleared."
      )
    ) {
      return;
    }

    setActivePage(nextPage);
  }

  function handleLogout() {
    if (
      activePage === "billing" &&
      !window.confirm(
        "Sign out? Any unsaved cart will be cleared."
      )
    ) {
      return;
    }

    onLogout();
  }

  return (
    <div className="app-layout">
      <header className="topbar">
        <strong>Smart Billing</strong>

        <div className="account-menu">
          <span className="role-badge">{user.role}</span>

          <button
            type="button"
            className="secondary-button"
            onClick={handleLogout}
          >
            Sign out
          </button>
        </div>
      </header>

      <nav className="app-navigation" aria-label="Main navigation">
        <button
          type="button"
          className={
            activePage === "account" ? "" : "secondary-button"
          }
          aria-pressed={activePage === "account"}
          onClick={() => changePage("account")}
        >
          My account
        </button>

        <button
          type="button"
          className={
            activePage === "billing" ? "" : "secondary-button"
          }
          aria-pressed={activePage === "billing"}
          onClick={() => changePage("billing")}
        >
          Billing
        </button>

        {isAdmin && (
          <>
            <button
              type="button"
              className={
                activePage === "products" ? "" : "secondary-button"
              }
              aria-pressed={activePage === "products"}
              onClick={() => changePage("products")}
            >
              Products
            </button>

            <button
              type="button"
              className={
                activePage === "dashboard" ? "" : "secondary-button"
              }
              aria-pressed={activePage === "dashboard"}
              onClick={() => changePage("dashboard")}
            >
              Dashboard
            </button>
          </>
        )}
      </nav>

      <main className="page-content">
        {activePage === "billing" ? (
          <BillingPage user={user} />
        ) : activePage === "products" && isAdmin ? (
          <ProductsPage />
        ) : activePage === "dashboard" && isAdmin ? (
          <DashboardPage />
        ) : (
          <>
            <p className="eyebrow">YOUR ACCOUNT</p>
            <h1>Welcome, {user.name || user.email}</h1>

            <section className="card">
              <h2>You are signed in</h2>

              <dl className="profile-details">
                <dt>Name</dt>
                <dd>{user.name || "Not provided"}</dd>

                <dt>Email</dt>
                <dd>{user.email}</dd>

                <dt>Role</dt>
                <dd>{user.role}</dd>
              </dl>
            </section>
          </>
        )}
      </main>
    </div>
  );
}