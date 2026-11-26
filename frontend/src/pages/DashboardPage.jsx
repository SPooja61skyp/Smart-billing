import { useEffect, useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import api, { getErrorMessage } from "../api/client";

const money = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});

const compactNumber = new Intl.NumberFormat("en-IN", {
  notation: "compact",
  maximumFractionDigits: 1,
});

const MONTH_NAMES = [
  "Jan", "Feb", "Mar", "Apr", "May", "Jun",
  "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
];

function getShopYear() {
  return Number(
    new Intl.DateTimeFormat("en-US", {
      timeZone: "Asia/Kolkata",
      year: "numeric",
    }).format(new Date())
  );
}

export default function DashboardPage() {
  const [yearInput, setYearInput] = useState(
    () => String(getShopYear())
  );

  const [request, setRequest] = useState(() => ({
    year: getShopYear(),
    refresh: 0,
  }));

  const [today, setToday] = useState(null);
  const [monthly, setMonthly] = useState([]);
  const [topProducts, setTopProducts] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [validationError, setValidationError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    let active = true;

    async function loadDashboard() {
      try {
        const [todayResponse, monthlyResponse, productsResponse] =
          await Promise.all([
            api.get("/dashboard/today", {
              signal: controller.signal,
            }),

            api.get("/dashboard/monthly", {
              params: {
                year: request.year,
              },
              signal: controller.signal,
            }),

            api.get("/dashboard/top-products", {
              params: {
                from: `${request.year}-01-01`,
                to: `${request.year}-12-31`,
                limit: 5,
              },
              signal: controller.signal,
            }),
          ]);

        if (
          !Array.isArray(monthlyResponse.data) ||
          !Array.isArray(productsResponse.data)
        ) {
          throw new Error("Unexpected dashboard response.");
        }

        const monthlyRows = monthlyResponse.data
          .map((item) => ({
            ...item,
            monthName: MONTH_NAMES[item.month - 1],
            salesTotal: Number(item.salesTotal),
          }))
          .sort((first, second) => first.month - second.month);

        const productRows = productsResponse.data.map((item) => ({
          ...item,
          quantitySold: Number(item.quantitySold),
          salesTotal: Number(item.salesTotal),
        }));

        if (active) {
          setToday(todayResponse.data);
          setMonthly(monthlyRows);
          setTopProducts(productRows);
        }
      } catch (requestError) {
        if (active && requestError.code !== "ERR_CANCELED") {
          setError(
            requestError.isAxiosError
              ? getErrorMessage(requestError)
              : requestError.message
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadDashboard();

    return () => {
      active = false;
      controller.abort();
    };
  }, [request]);

  function reloadDashboard(year) {
    setLoading(true);
    setError("");
    setValidationError("");

    setRequest((previous) => ({
      year,
      refresh: previous.refresh + 1,
    }));
  }

  function handleYearSubmit(event) {
    event.preventDefault();

    const year = Number(yearInput);

    if (
      !Number.isInteger(year) ||
      year < 2000 ||
      year > 2100
    ) {
      setValidationError("Enter a year between 2000 and 2100.");
      return;
    }

    reloadDashboard(year);
  }

  return (
    <section>
      <div className="products-heading">
        <div>
          <p className="eyebrow">SALES REPORTS</p>
          <h1 className="section-title">Dashboard</h1>

          <p className="muted">
            Sales amounts include GST and are after discounts.
            Business dates use India time.
          </p>
        </div>

        <button
          type="button"
          className="secondary-button"
          disabled={loading}
          onClick={() => reloadDashboard(request.year)}
        >
          Refresh reports
        </button>
      </div>

      <form
        className="dashboard-filter"
        onSubmit={handleYearSubmit}
      >
        <div className="form-field">
          <label htmlFor="report-year">Report year</label>

          <input
            id="report-year"
            type="number"
            min="2000"
            max="2100"
            step="1"
            value={yearInput}
            onChange={(event) => setYearInput(event.target.value)}
            disabled={loading}
            required
          />
        </div>

        <button type="submit" disabled={loading}>
          Load year
        </button>
      </form>

      {validationError && (
        <p className="error-message product-notice" role="alert">
          {validationError}
        </p>
      )}

      {loading ? (
        <section className="card">
          <p role="status">Loading sales reports...</p>
        </section>
      ) : error ? (
        <p className="error-message" role="alert">
          {error}
        </p>
      ) : (
        <>
          <div className="dashboard-stats">
            <section className="card">
              <h2 className="stat-label">Today's sales</h2>
              <p className="stat-value">
                {money.format(today?.salesTotal ?? 0)}
              </p>
              <p className="muted">{today?.date} · India time</p>
            </section>

            <section className="card">
              <h2 className="stat-label">Today's bills</h2>
              <p className="stat-value">
                {today?.billCount ?? 0}
              </p>
              <p className="muted">Saved bills for today</p>
            </section>
          </div>

          <section className="card dashboard-section">
            <h2>Monthly sales — {request.year}</h2>

            <p className="muted">
              Hover over a bar to see the sales amount.
              Months without sales appear as zero.
            </p>

            <div className="dashboard-chart">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={monthly}
                  margin={{ top: 15, right: 15, bottom: 5, left: 10 }}
                  accessibilityLayer
                >
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                  />

                  <XAxis
                    dataKey="monthName"
                    tick={{ fontSize: 12 }}
                  />

                  <YAxis
                    width={65}
                    tickFormatter={(value) =>
                      compactNumber.format(value)
                    }
                  />

                  <Tooltip
                    formatter={(value) => [
                      money.format(Number(value)),
                      "Sales",
                    ]}
                  />

                  <Bar
                    dataKey="salesTotal"
                    name="Sales"
                    fill="#176b52"
                    radius={[5, 5, 0, 0]}
                    maxBarSize={45}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>

            <details className="dashboard-details">
              <summary>View monthly figures</summary>

              <div className="table-scroll">
                <table className="products-table">
                  <thead>
                    <tr>
                      <th scope="col">Month</th>
                      <th scope="col">Bills</th>
                      <th scope="col">Sales</th>
                    </tr>
                  </thead>

                  <tbody>
                    {monthly.map((item) => (
                      <tr key={item.month}>
                        <td>{item.monthName}</td>
                        <td>{item.billCount}</td>
                        <td>{money.format(item.salesTotal)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </details>
          </section>

          <section className="card dashboard-section">
            <h2>Top five products — {request.year}</h2>

            <p className="muted">
              Ranked by units sold from January through December.
            </p>

            {topProducts.length === 0 ? (
              <p className="empty-state">
                No products were sold during this year.
              </p>
            ) : (
              <>
                <div className="dashboard-chart">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart
                      data={topProducts}
                      layout="vertical"
                      margin={{
                        top: 10,
                        right: 20,
                        bottom: 5,
                        left: 0,
                      }}
                      accessibilityLayer
                    >
                      <CartesianGrid
                        strokeDasharray="3 3"
                        horizontal={false}
                      />

                      <XAxis
                        type="number"
                        allowDecimals={false}
                      />

                      <YAxis
                        type="category"
                        dataKey="productName"
                        width={130}
                        tick={{ fontSize: 12 }}
                        tickFormatter={(name) =>
                          name.length > 18
                            ? `${name.slice(0, 18)}…`
                            : name
                        }
                      />

                      <Tooltip />

                      <Bar
                        dataKey="quantitySold"
                        name="Units sold"
                        fill="#d99a32"
                        radius={[0, 5, 5, 0]}
                        maxBarSize={40}
                      />
                    </BarChart>
                  </ResponsiveContainer>
                </div>

                <div className="table-scroll">
                  <table className="products-table">
                    <thead>
                      <tr>
                        <th scope="col">Product</th>
                        <th scope="col">Units sold</th>
                        <th scope="col">Sales</th>
                      </tr>
                    </thead>

                    <tbody>
                      {topProducts.map((product) => (
                        <tr key={product.productId}>
                          <td>{product.productName}</td>
                          <td>{product.quantitySold}</td>
                          <td>
                            {money.format(product.salesTotal)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </>
            )}
          </section>
        </>
      )}
    </section>
  );
}