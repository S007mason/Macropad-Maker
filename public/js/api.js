/**
 * MACROCAD 2D — Cliente HTTP para comunicación con el backend Java (puerto 8080)
 */
const MacropadAPI = (() => {
  const API_BASE_URL = 'http://localhost:8080';

  /**
   * Solicita al servidor Java el archivo .stl de la parte indicada ('malla' o 'base')
   * @param {Object} disenoMacropad - Datos de celdas, modelo/encaje MCU y dimensiones
   * @param {'malla'|'base'} parte - Pieza a generar
   * @returns {Promise<string>} Nombre del archivo descargado
   */
  async function descargarStl(disenoMacropad, parte = 'malla') {
    const response = await fetch(`${API_BASE_URL}/api/macropad/stl?parte=${encodeURIComponent(parte)}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(disenoMacropad)
    });

    if (!response.ok) {
      throw new Error(`Error del servidor Java (${response.status})`);
    }

    const blob = await response.blob();
    const nombreArchivo = extraerNombreArchivo(response) || `macropad_${parte}.stl`;

    const urlTemporal = window.URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = urlTemporal;
    enlace.download = nombreArchivo;
    document.body.appendChild(enlace);
    enlace.click();
    enlace.remove();
    window.URL.revokeObjectURL(urlTemporal);

    return nombreArchivo;
  }

  function extraerNombreArchivo(response) {
    const disposition = response.headers.get('Content-Disposition');
    if (!disposition) return null;
    const match = disposition.match(/filename="?([^"]+)"?/);
    return match ? match[1] : null;
  }

  return {
    descargarStl
  };
})();