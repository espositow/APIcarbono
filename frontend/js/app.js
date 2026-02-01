// frontend/js/app.js - lógica mínima para interagir com backend de cálculo e desenhar rota no Leaflet

const form = document.getElementById('route-form');
const clearBtn = document.getElementById('clear-btn');
const distanceEl = document.getElementById('distance');
const emissionEl = document.getElementById('emission');
const refEmissionEl = document.getElementById('refEmission');
const savedEl = document.getElementById('saved');

let map = L.map('map').setView([-23.55, -46.63], 12); // default São Paulo
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
  maxZoom: 19,
}).addTo(map);

let routeLayer = null;

function showResults(data){
  distanceEl.textContent = data.distance_km.toFixed(2) + ' km';
  emissionEl.textContent = (data.emission_kg).toFixed(3) + ' kg CO2';
  refEmissionEl.textContent = (data.reference_emission_kg).toFixed(3) + ' kg CO2';
  savedEl.textContent = (data.saved_kg).toFixed(3) + ' kg CO2 (' + (data.saved_percent).toFixed(1) + '%)';
}

function clearResults(){
  distanceEl.textContent = '—';
  emissionEl.textContent = '—';
  refEmissionEl.textContent = '—';
  savedEl.textContent = '—';
  if(routeLayer){map.removeLayer(routeLayer);routeLayer=null}
}

clearBtn.addEventListener('click', ()=>{document.getElementById('route-form').reset();clearResults()})

form.addEventListener('submit', async (e)=>{
  e.preventDefault();
  const formData = new FormData(form);
  const payload = {
    origin: formData.get('origin'),
    destination: formData.get('destination'),
    vehicleType: formData.get('vehicle'),
    passengers: Number(formData.get('passengers')) || 1,
    electricIntensity: formData.get('electricIntensity') ? Number(formData.get('electricIntensity')) : undefined
  };

  form.classList.add('loading');
  try{
    const res = await fetch('/api/calculate', {
      method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)
    });
    if(!res.ok) throw new Error('Erro ao calcular rota');
    const data = await res.json();
    showResults(data);

    // desenha rota se houver geojson
    if(data.geojson){
      if(routeLayer) map.removeLayer(routeLayer);
      routeLayer = L.geoJSON(data.geojson,{style:{color:'#2E8B57',weight:5,opacity:0.8}}).addTo(map);
      map.fitBounds(routeLayer.getBounds(),{padding:[20,20]});
    }
  }catch(err){
    alert(err.message||'Erro');
  }finally{
    form.classList.remove('loading');
  }
});
