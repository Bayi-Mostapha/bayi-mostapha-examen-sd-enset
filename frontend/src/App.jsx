import React, { useState } from 'react';
import Beneficiaries from './views/Beneficiaries.jsx';
import Transfers from './views/Transfers.jsx';
import Chat from './views/Chat.jsx';

const TABS = [
  { id: 'beneficiaries', label: 'Bénéficiaires' },
  { id: 'transfers', label: 'Virements' },
  { id: 'chat', label: 'Assistant' },
];

export default function App() {
  const [tab, setTab] = useState('beneficiaries');

  return (
    <div className="app">
      <header className="app-header">
        <h1>Bank POC</h1>
        <p className="subtitle">Gestion des bénéficiaires et des virements</p>
        <nav className="tabs">
          {TABS.map((item) => (
            <button
              key={item.id}
              type="button"
              className={tab === item.id ? 'tab active' : 'tab'}
              onClick={() => setTab(item.id)}
            >
              {item.label}
            </button>
          ))}
        </nav>
      </header>

      <main className="app-main">
        {tab === 'beneficiaries' && <Beneficiaries />}
        {tab === 'transfers' && <Transfers />}
        {tab === 'chat' && <Chat />}
      </main>
    </div>
  );
}
