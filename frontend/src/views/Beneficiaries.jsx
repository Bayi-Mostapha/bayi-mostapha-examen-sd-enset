import React, { useCallback, useEffect, useState } from 'react';
import { api, refetchSoon } from '../api.js';

const EMPTY_FORM = { firstName: '', lastName: '', rib: '', personType: 'PHYSICAL' };

export default function Beneficiaries() {
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    const data = await api.listBeneficiaries();
    setBeneficiaries(Array.isArray(data) ? data : []);
  }, []);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const data = await api.listBeneficiaries();
        if (active) setBeneficiaries(Array.isArray(data) ? data : []);
      } catch (err) {
        if (active) setError(err.message);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  const onChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const resetForm = () => {
    setForm(EMPTY_FORM);
    setEditingId(null);
  };

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    try {
      if (editingId) {
        await api.updateBeneficiary(editingId, form);
      } else {
        await api.createBeneficiary(form);
      }
      resetForm();
      await refetchSoon(load);
    } catch (err) {
      setError(err.message);
    }
  };

  const edit = (beneficiary) => {
    setError('');
    setEditingId(beneficiary.id);
    setForm({
      firstName: beneficiary.firstName || '',
      lastName: beneficiary.lastName || '',
      rib: beneficiary.rib || '',
      personType: beneficiary.personType || 'PHYSICAL',
    });
  };

  const remove = async (beneficiary) => {
    if (!window.confirm(`Supprimer ${beneficiary.firstName} ${beneficiary.lastName} ?`)) {
      return;
    }
    setError('');
    try {
      await api.deleteBeneficiary(beneficiary.id);
      if (editingId === beneficiary.id) resetForm();
      await refetchSoon(load);
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <section className="panel">
      <h2>Bénéficiaires</h2>
      {error && <p className="alert">{error}</p>}

      <form className="form-grid" onSubmit={submit}>
        <label>
          Prénom
          <input name="firstName" value={form.firstName} onChange={onChange} required />
        </label>
        <label>
          Nom
          <input name="lastName" value={form.lastName} onChange={onChange} required />
        </label>
        <label>
          RIB (24 chiffres)
          <input name="rib" value={form.rib} onChange={onChange} required maxLength={24} />
        </label>
        <label>
          Type de personne
          <select name="personType" value={form.personType} onChange={onChange}>
            <option value="PHYSICAL">Physique</option>
            <option value="MORAL">Morale</option>
          </select>
        </label>
        <div className="form-actions">
          <button type="submit" className="primary">
            {editingId ? 'Enregistrer' : 'Créer'}
          </button>
          {editingId && (
            <button type="button" className="ghost" onClick={resetForm}>
              Annuler
            </button>
          )}
        </div>
      </form>

      {loading ? (
        <p className="muted">Chargement…</p>
      ) : beneficiaries.length === 0 ? (
        <p className="muted">Aucun bénéficiaire enregistré.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Prénom</th>
              <th>Nom</th>
              <th>RIB</th>
              <th>Type</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {beneficiaries.map((beneficiary) => (
              <tr key={beneficiary.id}>
                <td>{beneficiary.firstName}</td>
                <td>{beneficiary.lastName}</td>
                <td className="mono">{beneficiary.rib}</td>
                <td>{beneficiary.personType === 'MORAL' ? 'Morale' : 'Physique'}</td>
                <td className="actions">
                  <button type="button" className="ghost" onClick={() => edit(beneficiary)}>
                    Modifier
                  </button>
                  <button type="button" className="danger" onClick={() => remove(beneficiary)}>
                    Supprimer
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
