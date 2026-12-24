import { useEffect, useRef, useState } from "react";
import axios from "axios";
import Keycloak from "keycloak-js";

const labels = {
  PENDING_PAYMENT: "En attente de paiement",
  CONFIRMED: "Confirmée",
  PAYMENT_FAILED: "Paiement refusé",
  CANCELLED: "Annulée",
  EXPIRED: "Expirée",
};

let session;
function login() {
  const auth = new Keycloak({
    url: import.meta.env.VITE_KEYCLOAK_URL || "http://localhost:8190",
    realm: import.meta.env.VITE_KEYCLOAK_REALM || "ticketflow",
    clientId: import.meta.env.VITE_KEYCLOAK_CLIENT || "ticketflow-app",
  });
  return auth
    .init({ onLoad: "login-required", pkceMethod: "S256" })
    .then(() => auth);
}

export default function Bookings() {
  const [rows, setRows] = useState([]);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState("");
  const [customer, setCustomer] = useState(null);
  const retry = useRef({});

  async function request(method = "get", path = "", data) {
    setBusy(true);
    setError("");
    try {
      session ??= login();
      const auth = await session;
      await auth.updateToken(30);
      const id = Number(auth.tokenParsed.customerId);
      if (!Number.isSafeInteger(id) || id <= 0) {
        setError("Aucun identifiant client associé au compte Keycloak.");
        return;
      }
      setCustomer(id);
      const headers = { Authorization: "Bearer " + auth.token };
      const response = await axios({
        method,
        headers,
        timeout: 15000,
        data,
        url:
          "/api/bookings" +
          (path || (method === "get" ? "/customer/" + id : "")),
      });
      if (method === "get") setRows(response.data);
      else {
        const booking = response.data;
        setRows((old) => [
          booking,
          ...old.filter((row) => row.id !== booking.id),
        ]);
        if (method === "post") retry.current = {};
        if (path.endsWith("/pay") && booking.status === "PENDING_PAYMENT")
          setError("Paiement en attente. Actualisez pour vérifier son état.");
      }
    } catch (e) {
      setError(
        e.response?.data?.message ||
          "Opération impossible. Vérifiez la connexion puis actualisez.",
      );
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => {
    const timer = setTimeout(() => void request(), 0);
    return () => clearTimeout(timer);
  }, []);

  function create(e) {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const eventId = Number(form.get("eventId"));
    const quantity = Number(form.get("quantity"));
    const fingerprint = [customer, eventId, quantity].join("-");
    if (retry.current.fingerprint !== fingerprint)
      retry.current = { fingerprint, key: crypto.randomUUID() };
    void request("post", "", {
      customerId: customer,
      eventId,
      quantity,
      idempotencyKey: retry.current.key,
    });
  }

  return (
    <main className="container py-5" style={{ maxWidth: 880 }}>
      <h1 className="fw-bold mb-4">Mes réservations</h1>
      <form
        onSubmit={create}
        className="row g-3 bg-white rounded-4 shadow-sm p-4 mx-0 mb-5 align-items-end"
      >
        <label className="col-sm-5">
          Numéro de l’événement
          <input
            className="form-control mt-2"
            name="eventId"
            type="number"
            min="1"
            required
          />
        </label>
        <label className="col-sm-3">
          Places
          <input
            className="form-control mt-2"
            name="quantity"
            type="number"
            min="1"
            defaultValue="1"
            required
          />
        </label>
        <button
          className="col-sm-4 btn btn-primary"
          disabled={busy || !customer}
        >
          Réserver
        </button>
      </form>
      {error && (
        <p role="alert" className="alert alert-warning">
          {error}
        </p>
      )}
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="h5 mb-0">Historique</h2>
        <button
          disabled={busy}
          className="btn btn-outline-secondary"
          onClick={() => request()}
        >
          {busy ? "Chargement…" : "Actualiser"}
        </button>
      </div>
      {!busy && !error && !rows.length && (
        <p>Aucune réservation pour le moment.</p>
      )}
      {rows.map((b) => (
        <article key={b.id} className="bg-white border rounded-4 p-4 mb-3">
          <div className="d-flex justify-content-between flex-wrap">
            <h3 className="h5">Événement nº {b.eventId}</h3>
            <strong>{labels[b.status] || b.status}</strong>
          </div>
          <p>
            Réservation nº {b.id} · {b.quantity} place(s) ·{" "}
            {Number(b.totalPrice).toFixed(2)}{" "}
            {import.meta.env.VITE_BOOKING_CURRENCY || "MAD"}
          </p>
          {b.status === "PENDING_PAYMENT" && (
            <>
              {b.expiresAt && (
                <p>
                  Échéance serveur le{" "}
                  {b.expiresAt.slice(0, 19).replace("T", " à ")}
                </p>
              )}
              <button
                disabled={busy}
                className="btn btn-primary me-2"
                onClick={() => request("patch", "/" + b.id + "/pay")}
              >
                Simuler le paiement
              </button>
              <button
                disabled={busy}
                className="btn btn-outline-danger"
                onClick={() => request("patch", "/" + b.id + "/cancel")}
              >
                Annuler
              </button>
            </>
          )}
        </article>
      ))}
    </main>
  );
}
