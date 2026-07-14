import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import StatusBadge from '../components/StatusBadge';

function emptyLine() {
  return { itemId: '', quantity: 1 };
}

export default function OrderDetail() {
  const { id } = useParams();
  const isNew = id === 'new';
  const navigate = useNavigate();
  const { user } = useAuth();

  const [order, setOrder] = useState(null);
  const [catalog, setCatalog] = useState([]);
  const [expiryDate, setExpiryDate] = useState('');
  const [lines, setLines] = useState([emptyLine()]);
  const [actionValue, setActionValue] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(!isNew);
  const [saving, setSaving] = useState(false);

  const canEdit =
    user?.role === 'CREATOR' &&
    (isNew || order?.status === 'DRAFT' || order?.status === 'RETURNED');
  const isPurchaserAction = user?.role === 'PURCHASER' && order?.status === 'SUBMITTED';

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const items = await api('/api/items');
        if (!cancelled) setCatalog(items);
        if (!isNew) {
          const data = await api(`/api/orders/${id}`);
          if (!cancelled) {
            setOrder(data);
            setExpiryDate(data.expiryDate);
            setLines(
              data.items.map((i) => ({
                itemId: String(i.itemId),
                quantity: i.quantity,
              })),
            );
          }
        } else {
          const tomorrow = new Date();
          tomorrow.setDate(tomorrow.getDate() + 14);
          if (!cancelled) setExpiryDate(tomorrow.toISOString().slice(0, 10));
        }
      } catch (err) {
        if (!cancelled) setError(err.message);
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [id, isNew]);

  function updateLine(index, field, value) {
    setLines((prev) => prev.map((line, i) => (i === index ? { ...line, [field]: value } : line)));
  }

  function addLine() {
    setLines((prev) => [...prev, emptyLine()]);
  }

  function removeLine(index) {
    setLines((prev) => (prev.length === 1 ? prev : prev.filter((_, i) => i !== index)));
  }

  function buildPayload() {
    return {
      expiryDate,
      items: lines.map((l) => ({
        itemId: Number(l.itemId),
        quantity: Number(l.quantity),
      })),
    };
  }

  async function persistOrder() {
    const payload = buildPayload();
    if (isNew) {
      return api('/api/orders', { method: 'POST', body: JSON.stringify(payload) });
    }
    return api(`/api/orders/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
  }

  async function run(action) {
    setError('');
    setMessage('');
    setSaving(true);
    try {
      await action();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function saveDraft() {
    await run(async () => {
      const saved = await persistOrder();
      setOrder(saved);
      setMessage('Draft saved');
      if (isNew) navigate(`/orders/${saved.id}`, { replace: true });
    });
  }

  async function submitOrder() {
    await run(async () => {
      const saved = await persistOrder();
      const submitted = await api(`/api/orders/${saved.id}/submit`, { method: 'POST' });
      setOrder(submitted);
      setMessage('Submitted to purchaser');
      navigate(`/orders/${submitted.id}`, { replace: true });
    });
  }

  async function purchaserAction(action) {
    if (!actionValue.trim()) {
      setError(action === 'complete' ? 'Transaction reference is required' : 'A note is required');
      return;
    }
    await run(async () => {
      const updated = await api(`/api/orders/${id}/${action}`, {
        method: 'POST',
        body: JSON.stringify({ value: actionValue.trim() }),
      });
      setOrder(updated);
      setActionValue('');
      setMessage(`Order ${updated.status.toLowerCase()}`);
    });
  }

  if (loading) {
    return <p className="px-4 py-8 text-center text-slate-500">Loading…</p>;
  }

  return (
    <div className="mx-auto max-w-3xl px-4 py-8">
      <Link to="/" className="text-sm text-slate-500 hover:text-slate-800">
        ← Back to requests
      </Link>

      <div className="mt-4 flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
          {isNew ? 'New request' : `Request #${order?.id}`}
        </h1>
        {order && <StatusBadge status={order.status} />}
      </div>

      {order?.note && (
        <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
          Note: {order.note}
        </div>
      )}
      {order?.txnRef && (
        <div className="mt-4 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900">
          Transaction ref: {order.txnRef}
        </div>
      )}

      <div className="mt-6 space-y-6 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Expiry date</label>
          {canEdit ? (
            <input
              type="date"
              value={expiryDate}
              onChange={(e) => setExpiryDate(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-slate-500 focus:ring-2 focus:ring-slate-200"
            />
          ) : (
            <p className="text-sm text-slate-800">{order?.expiryDate}</p>
          )}
        </div>

        <div>
          <div className="mb-2 flex items-center justify-between">
            <h2 className="text-sm font-medium text-slate-700">Items</h2>
            {canEdit && (
              <button type="button" onClick={addLine} className="text-sm text-slate-600 hover:text-slate-900">
                + Add item
              </button>
            )}
          </div>

          <div className="space-y-3">
            {canEdit
              ? lines.map((line, index) => (
                  <div key={index} className="flex flex-col gap-2 sm:flex-row sm:items-center">
                    <select
                      value={line.itemId}
                      onChange={(e) => updateLine(index, 'itemId', e.target.value)}
                      className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    >
                      <option value="">Select item…</option>
                      {catalog.map((item) => (
                        <option key={item.id} value={item.id}>
                          {item.name}
                        </option>
                      ))}
                    </select>
                    <input
                      type="number"
                      min={1}
                      value={line.quantity}
                      onChange={(e) => updateLine(index, 'quantity', e.target.value)}
                      className="w-24 rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    />
                    <button
                      type="button"
                      onClick={() => removeLine(index)}
                      className="text-sm text-red-600 hover:text-red-700"
                    >
                      Remove
                    </button>
                  </div>
                ))
              : (
                <table className="min-w-full text-sm">
                  <thead>
                    <tr className="border-b border-slate-100 text-left text-xs uppercase text-slate-500">
                      <th className="py-2 font-medium">Item</th>
                      <th className="py-2 font-medium">Qty</th>
                    </tr>
                  </thead>
                  <tbody>
                    {order?.items?.map((item) => (
                      <tr key={item.itemId} className="border-b border-slate-50">
                        <td className="py-2 text-slate-800">{item.itemName}</td>
                        <td className="py-2 text-slate-800">{item.quantity}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
          </div>
        </div>

        {error && <p className="text-sm text-red-600">{error}</p>}
        {message && <p className="text-sm text-emerald-600">{message}</p>}

        {canEdit && (
          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              disabled={saving}
              onClick={saveDraft}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-60"
            >
              Save draft
            </button>
            <button
              type="button"
              disabled={saving}
              onClick={submitOrder}
              className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-60"
            >
              Submit to purchaser
            </button>
          </div>
        )}

        {isPurchaserAction && (
          <div className="space-y-3 border-t border-slate-100 pt-4">
            <label className="mb-1 block text-sm font-medium text-slate-700">
              Transaction ref / note
            </label>
            <input
              value={actionValue}
              onChange={(e) => setActionValue(e.target.value)}
              placeholder="Required for complete, reject, or return"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <div className="flex flex-wrap gap-3">
              <button
                type="button"
                disabled={saving}
                onClick={() => purchaserAction('complete')}
                className="rounded-lg bg-emerald-700 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-600 disabled:opacity-60"
              >
                Complete
              </button>
              <button
                type="button"
                disabled={saving}
                onClick={() => purchaserAction('return')}
                className="rounded-lg border border-amber-300 bg-amber-50 px-4 py-2 text-sm font-medium text-amber-900 hover:bg-amber-100 disabled:opacity-60"
              >
                Return to creator
              </button>
              <button
                type="button"
                disabled={saving}
                onClick={() => purchaserAction('reject')}
                className="rounded-lg border border-red-300 bg-white px-4 py-2 text-sm font-medium text-red-700 hover:bg-red-50 disabled:opacity-60"
              >
                Reject
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
