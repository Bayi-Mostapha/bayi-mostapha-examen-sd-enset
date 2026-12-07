import React, { useCallback, useEffect, useState } from 'react';
import { api, refetchSoon } from '../api.js';

const STATUS_LABELS = {
  PENDING: 'En attente',
  EXECUTED: 'Exécuté',
  REJECTED: 'Rejeté',
  CANCELED: 'Annulé',
};

const EMPTY_FORM = {
  beneficiaryId: '',
  sourceRib: '',
  amount: '',
  description: '',
  type: 'NORMAL',
};

const formatAmount = (value) =>
  Number(value || 0).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

const formatDate = (value) => {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleString('fr-FR');
};

export default function Transfers() {
  const [transfers, setTransfers] = useState([]);
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    const [transferList, beneficiaryList] = await Promise.all([
      api.listTransfers(statusFilter),
      api.listBeneficiaries(),
    ]);
    setTransfers(Array.isArray(transferList) ? transferList : []);
    setBeneficiaries(Array.isArray(beneficiaryList) ? beneficiaryList : []);
  }, [statusFilter]);

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      try {
        const [transferList, beneficiaryList] = await Promise.all([
          api.listTransfers(statusFilter),
          api.listBeneficiaries(),
        ]);
        if (!active) return;
        setTransfers(Array.isArray(transferList) ? transferList : []);
        setBeneficiaries(Array.isArray(beneficiaryList) ? beneficiaryList : []);
      } catch (err) {
        if (active) setError(err.message);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [statusFilter]);

  const beneficiaryName = (id) => {
    const match = beneficiaries.find((beneficiary) => beneficiary.id === id);
    return match ? `${match.firstName} ${match.lastName}` : id || '—';
  };

  const onChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    try {
      await api.createTransfer({
        beneficiaryId: form.beneficiaryId,
        sourceRib: form.sourceRib,
        amount: Number(form.amount),
        description: form.description,
        type: form.type,
      });
      setForm(EMPTY_FORM);
      await refetchSoon(load);
    } catch (err) {
      setError(err.message);
    }
  };

  const runAction = async (action) => {
    setError('');
    try {
      await action();
      await refetchSoon(load);
    } catch (err) {
      setError(err.message);
    }
  };

  const reject = (transfer) => {
    const reason = window.prompt('Motif du rejet ?', '');
    if (reason === null) return;
    runAction(() => api.rejectTransfer(transfer.id, reason.trim() || 'Rejeté'));
  };

  return (
    <section className="panel">
      <h2>Virements</h2>
      {error && <p className="alert">{error}</p>}

      <form className="form-grid" onSubmit={submit}>
        <label>
          Bénéficiaire
          <select name="beneficiaryId" value={form.beneficiaryId} onChange={onChange} required>
            <option value="">— Sélectionner —</option>
            {beneficiaries.map((beneficiary) => (
              <option key={beneficiary.id} value={beneficiary.id}>
                {beneficiary.firstName} {beneficiary.lastName}
              </option>
            ))}
          </select>
        </label>
        <label>
          RIB source (24 chiffres)
          <input name="sourceRib" value={form.sourceRib} onChange={onChange} required maxLength={24} />
        </label>
        <label>
          Montant (DH)
          <input
            name="amount"
            type="number"
            step="0.01"
            min="0"
            value={form.amount}
            onChange={onChange}
            required
          />
        </label>
        <label>
          Description
          <input name="description" value={form.description} onChange={onChange} required />
        </label>
        <label>
          Type
          <select name="type" value={form.type} onChange={onChange}>
            <option value="NORMAL">Normal</option>
            <option value="INSTANT">Instantané</option>
          </select>
        </label>
        <div className="form-actions">
          <button type="submit" className="primary">
            Créer le virement
          </button>
        </div>
      </form>

      <div className="toolbar">
        <label>
          Filtrer par statut
          <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="">Tous</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
      </div>

      {loading ? (
        <p className="muted">Chargement…</p>
      ) : transfers.length === 0 ? (
        <p className="muted">Aucun virement pour ce filtre.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Date</th>
              <th>Bénéficiaire</th>
              <th>RIB source</th>
              <th>Montant</th>
              <th>Description</th>
              <th>Type</th>
              <th>Statut</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {transfers.map((transfer) => {
              const pending = transfer.status === 'PENDING';
              return (
                <tr key={transfer.id}>
                  <td>{formatDate(transfer.date)}</td>
                  <td>{beneficiaryName(transfer.beneficiaryId)}</td>
                  <td className="mono">{transfer.sourceRib}</td>
                  <td className="amount">{formatAmount(transfer.amount)} DH</td>
                  <td>
                    {transfer.description}
                    {transfer.rejectionReason ? (
                      <span className="muted"> — motif : {transfer.rejectionReason}</span>
                    ) : null}
                  </td>
                  <td>{transfer.type === 'INSTANT' ? 'Instantané' : 'Normal'}</td>
                  <td>
                    <span className={`badge status-${transfer.status}`}>
                      {STATUS_LABELS[transfer.status] || transfer.status}
                    </span>
                  </td>
                  <td className="actions">
                    <button
                      type="button"
                      className="ghost"
                      disabled={!pending}
                      onClick={() => runAction(() => api.executeTransfer(transfer.id))}
                    >
                      Exécuter
                    </button>
                    <button
                      type="button"
                      className="ghost"
                      disabled={!pending}
                      onClick={() => reject(transfer)}
                    >
                      Rejeter
                    </button>
                    <button
                      type="button"
                      className="danger"
                      disabled={!pending}
                      onClick={() => runAction(() => api.cancelTransfer(transfer.id))}
                    >
                      Annuler
                    </button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      )}
    </section>
  );
}
