# World Cup Betting Frontend

Static frontend for the Spring Cloud World Cup betting project.

## Run

```powershell
cd F:\Aweifuwu\worldcup-betting\frontend
python -m http.server 5500
```

Open `http://127.0.0.1:5500/index.html`.

The API Gateway defaults to `http://localhost:9000`. Override it in the browser console when needed:

```js
localStorage.setItem('wc_api_base', 'http://localhost:9000')
```

## Test

```powershell
npm test
```
