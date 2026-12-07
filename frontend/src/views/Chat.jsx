import React, { useRef, useState } from 'react';
import { api } from '../api.js';

const WELCOME = {
  role: 'bot',
  text: "Bonjour ! Posez-moi une question sur les bénéficiaires ou les virements. Par exemple : « combien de virements en attente ? »",
};

export default function Chat() {
  const [messages, setMessages] = useState([WELCOME]);
  const [input, setInput] = useState('');
  const [conversationId, setConversationId] = useState(null);
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);
  const listRef = useRef(null);

  const scrollToEnd = () => {
    requestAnimationFrame(() => {
      if (listRef.current) {
        listRef.current.scrollTop = listRef.current.scrollHeight;
      }
    });
  };

  const send = async (event) => {
    event.preventDefault();
    const message = input.trim();
    if (!message || sending) return;

    setError('');
    setInput('');
    setSending(true);
    setMessages((current) => [...current, { role: 'user', text: message }]);
    scrollToEnd();

    try {
      const response = await api.chat(message, conversationId);
      setConversationId(response.conversationId);
      setMessages((current) => [
        ...current,
        { role: 'bot', text: response.reply, mode: response.mode, toolsUsed: response.toolsUsed || [] },
      ]);
    } catch (err) {
      setError(err.message);
      setMessages((current) => [
        ...current,
        { role: 'bot', text: `Erreur : ${err.message}` },
      ]);
    } finally {
      setSending(false);
      scrollToEnd();
    }
  };

  return (
    <section className="panel">
      <h2>Assistant</h2>
      {error && <p className="alert">{error}</p>}

      <div className="chat-list" ref={listRef}>
        {messages.map((message, index) => (
          <div key={index} className={`bubble ${message.role}`}>
            <p>{message.text}</p>
            {message.role === 'bot' && message.mode && (
              <span className="bubble-meta">
                Mode : {message.mode}
                {message.toolsUsed && message.toolsUsed.length > 0
                  ? ` · outils : ${message.toolsUsed.join(', ')}`
                  : ''}
              </span>
            )}
          </div>
        ))}
        {sending && <p className="muted">L'assistant réfléchit…</p>}
      </div>

      <form className="chat-form" onSubmit={send}>
        <input
          value={input}
          onChange={(event) => setInput(event.target.value)}
          placeholder="Votre question…"
          aria-label="Votre question"
        />
        <button type="submit" className="primary" disabled={sending || !input.trim()}>
          Envoyer
        </button>
      </form>
    </section>
  );
}
