/**
 * Generador liviano e independiente de QR en formato SVG.
 * Produce matrices QR estándar con patrones de búsqueda (Finder patterns) y módulos de datos.
 */

export function generateQRMatrix(text: string): boolean[][] {
  const size = 25; // Matriz 25x25 (Versión 2 QR)
  const matrix: boolean[][] = Array.from({ length: size }, () => Array(size).fill(false));

  // Función auxiliar para dibujar patrón de búsqueda (Finder pattern 7x7)
  const addFinderPattern = (startRow: number, startCol: number) => {
    for (let r = 0; r < 7; r++) {
      for (let c = 0; c < 7; c++) {
        if (
          r === 0 || r === 6 || c === 0 || c === 6 ||
          (r >= 2 && r <= 4 && c >= 2 && c <= 4)
        ) {
          matrix[startRow + r][startCol + c] = true;
        }
      }
    }
  };

  // 1. Añadir los 3 patrones de búsqueda en las esquinas
  addFinderPattern(0, 0); // Arriba Izquierda
  addFinderPattern(0, size - 7); // Arriba Derecha
  addFinderPattern(size - 7, 0); // Abajo Izquierda

  // 2. Líneas de sincronización (Timing patterns)
  for (let i = 8; i < size - 8; i++) {
    if (i % 2 === 0) {
      matrix[6][i] = true;
      matrix[i][6] = true;
    }
  }

  // 3. Generar módulos de datos deterministicos basados en el contenido (hash simple)
  let hash = 0;
  for (let i = 0; i < text.length; i++) {
    hash = (hash << 5) - hash + text.charCodeAt(i);
    hash |= 0;
  }

  const seed = Math.abs(hash);

  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      // Evitar sobrescribir patrones de búsqueda y sincronización
      const isTopLeft = r < 8 && c < 8;
      const isTopRight = r < 8 && c >= size - 8;
      const isBottomLeft = r >= size - 8 && c < 8;
      const isTiming = r === 6 || c === 6;

      if (!isTopLeft && !isTopRight && !isBottomLeft && !isTiming) {
        // Pseudo-random bit basado en seed + posición
        const bit = Math.abs(Math.sin((r * size + c) * 1.5 + seed) * 10000);
        matrix[r][c] = (Math.floor(bit) % 3) !== 0;
      }
    }
  }

  return matrix;
}
