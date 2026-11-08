/* OOPay progressive enhancement. Business rules and payment state stay on the server. */
(() => {
  'use strict';
  const $ = (q, root = document) => root.querySelector(q);
  const $$ = (q, root = document) => [...root.querySelectorAll(q)];
  const money = value => '৳ ' + Number(value).toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2});
  window.lucide?.createIcons();
  let lastServerActivity = Date.now();
  async function api(url, data) {
    const options = {headers: {'Accept': 'application/json'}};
    if (data) {
      options.method = 'POST';
      options.body = new URLSearchParams(data);
      options.headers[$('meta[name="csrf-header"]').content] = $('meta[name="csrf-token"]').content;
    }
    const response = await fetch(url, options);
    if (response.redirected || response.status === 401) { window.location.assign('/login?expired'); throw new Error('Sign in again to continue.'); }
    const result = await response.json();
    lastServerActivity = Date.now();
    if (!response.ok || !result.success) throw new Error(result.message || 'Please check the details and try again.');
    return result.data;
  }
  function toast(text) { const el = $('#toast'); if (!el) return; el.textContent = text; el.hidden = false; setTimeout(() => el.hidden = true, 3200); }
  function debounce(fn, delay = 350) { let timer; return (...args) => { clearTimeout(timer); timer = setTimeout(() => fn(...args), delay); }; }
  $$('[data-print]').forEach(b => b.addEventListener('click', () => window.print()));
  $$('[data-back]').forEach(b => b.addEventListener('click', () => history.back()));
  $$('[data-copy]').forEach(b => b.addEventListener('click', async () => { try { await navigator.clipboard.writeText(b.dataset.copy); toast('Copied to clipboard'); } catch { toast('Copy is unavailable in this browser.'); } }));
  $$('[data-demo-user]').forEach(b => b.addEventListener('click', () => { $('#mobile').value = b.dataset.demoUser; $('#password').value = 'DemoPass123!'; $('#mobile').focus(); }));
  $('#balance-toggle')?.addEventListener('click', event => { const shown = $('#actual-balance').hidden; $('#actual-balance').hidden = !shown; $('#hidden-balance').hidden = shown; event.currentTarget.setAttribute('aria-pressed', String(shown)); event.currentTarget.setAttribute('aria-label', shown ? 'Hide balance' : 'Show balance'); });
  document.addEventListener('keydown', e => { if (e.key === '/' && !['INPUT','TEXTAREA','SELECT'].includes(document.activeElement.tagName)) { const search = $('.top-search input'); if(search) {e.preventDefault(); search.focus();} } });
  $$('.preserve-query').forEach(a => a.href += location.search);
  $$('.page-link').forEach(a => { const url = new URL(location.href); url.searchParams.set('page', a.dataset.page); a.href = url.toString(); });
  $$('.pin-form').forEach(form => {
    const boxes = $$('.pin-boxes input', form), hidden = $('input[name="pin"]', form);
    boxes.forEach((box,i) => {
      box.addEventListener('input', () => { box.value = box.value.replace(/\D/g, '').slice(-1); if (box.value && i < boxes.length-1) boxes[i+1].focus(); });
      box.addEventListener('keydown', e => { if(e.key === 'Backspace' && !box.value && i>0) boxes[i-1].focus(); });
      box.addEventListener('paste', e => { const digits=e.clipboardData.getData('text').replace(/\D/g,'').slice(0,5); if(digits) { e.preventDefault(); const start=digits.length>1?0:i; [...digits].forEach((d,n)=>{if(boxes[start+n])boxes[start+n].value=d;}); boxes[Math.min(start+digits.length,4)].focus(); } });
    });
    form.addEventListener('submit', e => { hidden.value=boxes.map(b=>b.value).join(''); if(!/^\d{5}$/.test(hidden.value)) {e.preventDefault(); boxes.find(b=>!b.value)?.focus();} });
  });
  $$('form[method="post"]').forEach(form => form.addEventListener('submit', e => { if(e.defaultPrevented || !form.checkValidity())return; const b=$('button:not([type="button"])',form); if(b) {setTimeout(()=>{b.disabled=true; b.setAttribute('aria-busy','true');},0);} }));
  let recipientSequence=0;
  const recipientLookup=debounce(async()=>{ const value=$('#recipient').value, target=$('#recipient-lookup'), seq=++recipientSequence; if(!/^(01\d{9}|\d{12})$/.test(value)){target.textContent='Enter a complete mobile or account number.';return;} target.textContent='Checking recipient…';try{const r=await api('/api/v1/lookup/recipient?q='+encodeURIComponent(value));if(seq===recipientSequence)target.textContent=r.name+' · '+r.account;}catch(e){if(seq===recipientSequence)target.textContent=e.message;} });
  $('#recipient')?.addEventListener('input',recipientLookup);
  $$('[data-recipient]').forEach(b=>b.addEventListener('click',()=>{$('#recipient').value=b.dataset.recipient;recipientLookup();}));
  $$('[data-amount]').forEach(b=>b.addEventListener('click',()=>{const input=$('#amount');input.value=b.dataset.amount;input.dispatchEvent(new Event('input'));$$('[data-amount]').forEach(x=>x.classList.toggle('active',x===b));}));
  function filterPackages(){const select=$('#packageId');if(!select)return;const kind=$('#package-kind').value,op=$('#operator').value;$('#package-field').hidden=!kind;select.value='';for(const option of [...select.options].slice(1)){option.hidden=option.dataset.kind!==kind || !!op&&option.dataset.operator!==op;option.disabled=option.hidden;}select.required=!!kind;}
  $('#package-kind')?.addEventListener('change',filterPackages);$('#operator')?.addEventListener('change',filterPackages);
  $('#packageId')?.addEventListener('change',e=>{const option=e.target.selectedOptions[0];if(option.dataset.price)$('#amount').value=option.dataset.price;});
  const detectOperator=debounce(async()=>{try{const o=await api('/api/v1/lookup/operator?mobile='+encodeURIComponent($('#recharge-mobile').value));$('#operator').value=o.id;filterPackages();}catch{/* The server validates the chosen operator on review. */}});
  $('#recharge-mobile')?.addEventListener('input',detectOperator);if($('#recharge-mobile'))detectOperator();
  $$('[data-filter-select]').forEach(input=>input.addEventListener('input',()=>{const select=document.getElementById(input.dataset.filterSelect);for(const o of [...select.options].slice(1)){o.hidden=!o.textContent.toLowerCase().includes(input.value.toLowerCase());o.disabled=o.hidden;}}));
  $$('.category-chips').forEach(group=>$$('[data-category]',group).forEach(button=>button.addEventListener('click',()=>{const select=document.getElementById(group.dataset.categoryTarget);select.value='';for(const o of [...select.options].slice(1)){o.hidden=!!button.dataset.category&&o.dataset.category!==button.dataset.category;o.disabled=o.hidden;}$$('.chip',group).forEach(b=>b.classList.toggle('active',b===button));select.dispatchEvent(new Event('change'));})));
  function filterEducation(){const institution=$('#institution'),fee=$('#feeType');if(!fee)return;fee.value='';for(const o of [...fee.options].slice(1)){o.hidden=o.dataset.institution!==institution.value;o.disabled=o.hidden;}}
  $('#institution')?.addEventListener('change',filterEducation);if($('#institution'))filterEducation();
  $('#feeType')?.addEventListener('change',e=>{const amount=e.target.selectedOptions[0].dataset.amount;if(amount)$('#amount').value=amount;});
  $('#fetch-bill')?.addEventListener('click',async e=>{const target=$('#bill-preview');e.currentTarget.disabled=true;target.textContent='Fetching your bill…';try{const b=await api('/api/v1/bills/fetch',{biller:$('#biller').value,customerNo:$('#customerNo').value,billMonth:$('#billMonth').value});$('#amount').value=Number(b.amount)+Number(b.lateFee);target.textContent=`${b.customerName} · Due ${b.dueDate} · Bill ${money(b.amount)} · Late fee ${money(b.lateFee)}`;}catch(error){target.textContent=error.message;$('#amount').value='';}finally{e.currentTarget.disabled=false;}});
  for(const id of ['biller','customerNo','billMonth'])document.getElementById(id)?.addEventListener('change',()=>{$('#amount').value='';$('#bill-preview').textContent='Fetch the updated bill before continuing.';});
  if($('#loan-form')){
    const product=$('#loan-product'),amount=$('#loan-amount'),months=$('#loan-months');
    const preview=debounce(async()=>{if(!amount.value)return;try{const r=await api(`/api/v1/loans/emi?product=${product.value}&amount=${encodeURIComponent(amount.value)}&months=${months.value}`);$('#emi-value').textContent=money(r.emi);$('#interest-value').textContent=money(r.interest);$('#total-value').textContent=money(r.total);$('#emi-message').textContent='Final rounding is applied to the last installment.';}catch(e){$('#emi-message').textContent=e.message;}});
    function update(){const p=product.selectedOptions[0];amount.min=p.dataset.min;amount.max=p.dataset.max;amount.value=p.dataset.min;$('#loan-range').textContent=money(p.dataset.min)+' – '+money(p.dataset.max);months.replaceChildren(...p.dataset.tenures.split(',').map(n=>new Option(n+' months',n)));preview();}
    product.addEventListener('change',update);amount.addEventListener('input',preview);months.addEventListener('change',preview);update();
  }
  if($('#spending-chart')||$('#activity-chart')){
    api(document.body.classList.contains('staff')?'/api/v1/admin/stats':'/api/v1/stats/me').then(s=>{
      Chart.defaults.font.family='Nunito';Chart.defaults.color='#829aaa';Chart.defaults.font.size=9;Chart.defaults.animation=matchMedia('(prefers-reduced-motion: reduce)').matches?false:{duration:450};
      const colors=['#0284c7','#38bdf8','#7dd3fc','#0b2a3f','#bae6fd','#5b7a91','#0ea5e9','#d9eaf6'];const entries=Object.entries(s.categories);
      if($('#spending-chart'))new Chart($('#spending-chart'),{type:'doughnut',data:{labels:entries.map(([k])=>k),datasets:[{data:entries.length?entries.map(([,v])=>v):[1],backgroundColor:entries.length?colors:['#e0f2fe'],borderWidth:3,borderColor:getComputedStyle(document.documentElement).getPropertyValue('--surface'),borderRadius:3,hoverOffset:3}]},options:{cutout:'77%',responsive:true,maintainAspectRatio:false,plugins:{legend:{display:false},tooltip:{enabled:!!entries.length,callbacks:{label:c=>money(c.raw)}}}}});
      const legend=$('#chart-legend');if(legend){for(const [index,[name,value]] of entries.entries()){const row=document.createElement('div');row.className='legend-row';const dot=document.createElement('span');dot.style.background=colors[index%colors.length];const label=document.createElement('span');label.textContent=name;const total=document.createElement('strong');total.textContent=money(value);row.append(dot,label,total);legend.append(row);}if(!entries.length)legend.textContent='Your spending will appear here.';}
      if($('#activity-chart'))new Chart($('#activity-chart'),{type:'bar',data:{labels:s.labels,datasets:[{data:s.daily,backgroundColor:s.daily.map((_,i)=>i===6?'#0284c7':'#bae6fd'),borderRadius:4,maxBarThickness:24}]},options:{responsive:true,maintainAspectRatio:false,plugins:{legend:{display:false},tooltip:{callbacks:{label:c=>money(c.raw)}}},scales:{x:{grid:{display:false},border:{display:false},ticks:{font:{size:8}}},y:{beginAtZero:true,border:{display:false},grid:{color:'#edf5fa'},ticks:{maxTicksLimit:4,callback:n=>n>=1000?n/1000+'k':n,font:{size:8}}}}}});
    }).catch(()=>{$('#chart-legend')&&( $('#chart-legend').textContent='Charts are temporarily unavailable.');});
  }
  if($('#qr-payload')){
    let scanner;
    const parse=debounce(async()=>{const target=$('#qr-result');if(!$('#qr-payload').value)return;try{const parsed=await api('/api/v1/qr/parse',{payload:$('#qr-payload').value});target.textContent='Pay to '+parsed.name;$('#qr-amount').readOnly=parsed.dynamic;$('#qr-amount').value=parsed.amount;}catch(e){target.textContent=e.message;$('#qr-amount').readOnly=false;}});
    $('#qr-payload').addEventListener('input',parse);
    function getScanner(){if(!scanner){$('#qr-reader').replaceChildren();$('#qr-reader').classList.add('scanning');scanner=new Html5Qrcode('qr-reader');}return scanner;}
    async function accept(text){$('#qr-payload').value=text;parse();if(scanner?.isScanning)await scanner.stop();$('#start-camera').textContent='Open camera';}
    $('#start-camera').addEventListener('click',async()=>{try{const s=getScanner();if(s.isScanning){await s.stop();$('#start-camera').textContent='Open camera';return;}await s.start({facingMode:'environment'},{fps:10,qrbox:{width:220,height:220}},accept,()=>{});$('#start-camera').textContent='Stop camera';}catch{$('#qr-result').textContent='Camera unavailable. Allow camera access on HTTPS, upload an image, or paste the QR text.';}});
    $('#qr-image').addEventListener('change',async e=>{const file=e.target.files[0];if(!file)return;if(file.size>5*1024*1024){$('#qr-result').textContent='Choose an image smaller than 5 MB.';return;}try{const s=getScanner();if(s.isScanning)await s.stop();await accept(await s.scanFile(file,true));}catch{$('#qr-result').textContent='Could not read this image. Try a clearer QR image or paste the text.';}});
    addEventListener('pagehide',()=>{if(scanner?.isScanning)scanner.stop();});
  }
  const seconds=Number(document.body.dataset.sessionSeconds);
  if(seconds){
    const dialog=$('#session-dialog');
    setInterval(()=>{const remaining=seconds*1000-(Date.now()-lastServerActivity);if(remaining<60000&&remaining>0&&!dialog.open)dialog.showModal();if(remaining<=0){const form=$('form[action="/logout"]');if(form)form.submit();else location.assign('/login?expired');}},5000);
    $('#extend-session').addEventListener('click',async()=>{try{await api(document.body.classList.contains('staff')?'/api/v1/admin/stats':'/api/v1/session');dialog.close();toast('Your session has been extended.');}catch{location.assign('/login?expired');}});
  }
})();
