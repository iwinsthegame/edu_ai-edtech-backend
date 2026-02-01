const messagesEl = document.getElementById('messages');
const form = document.getElementById('composer');
const input = document.getElementById('input');
const examTypeSelect = document.getElementById('examType');

function appendMessage(text, who, renderMarkdown = false){
  const el = document.createElement('div');
  el.className = 'msg ' + who;

  if (renderMarkdown && window.marked && window.DOMPurify) {
    // Convert Markdown -> HTML, then sanitize to prevent XSS
    const rawHtml = marked.parse(text);
    const safe = DOMPurify.sanitize(rawHtml);
    el.innerHTML = safe;
  } else {
    el.innerText = text;
  }

  messagesEl.appendChild(el);
  messagesEl.scrollTop = messagesEl.scrollHeight;
}

function setLoading(loading){
  const btn = document.getElementById('send');
  btn.disabled = loading;
  btn.innerText = loading ? 'Thinking…' : 'Send';
}

form.addEventListener('submit', async (e)=>{
  e.preventDefault();
  const q = input.value.trim();
  if(!q) return;
  
  const examType = examTypeSelect.value;
  appendMessage(q, 'user');
  input.value = '';
  setLoading(true);

  try{
    const payload = {question: q};
    if(examType) {
      payload.examType = examType;
    }
    
    const res = await fetch('/api/ask', {
      method: 'POST',
      headers: {'Content-Type':'application/json'},
      body: JSON.stringify(payload)
    });

    if(!res.ok){
      const txt = await res.text();
      appendMessage('Error: ' + txt, 'ai');
    } else {
      const text = await res.text();
      // Render Markdown safely for AI responses
      appendMessage(text, 'ai', true);
    }
  }catch(err){
    appendMessage('Network error', 'ai');
    console.error(err);
  }finally{
    setLoading(false);
  }
});

// quick welcome
appendMessage('Hi — ask me anything. I explain concepts simply.', 'ai');
