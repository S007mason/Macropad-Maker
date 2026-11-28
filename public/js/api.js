async function enviarHabitoAlServidor(nuevoHabito){
    fetch('https://ejemplo.com/api/usuarios', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    nombre: "Juan",
    edad: 25
  })
});
}
export function obtenerHola() {
    return fetch("http://localhost:8080/api/hola")
        .then(response => {
            if (!response.ok) {
                throw new Error("Error HTTP: " + response.status);
            }
            return response.text();
        });
}