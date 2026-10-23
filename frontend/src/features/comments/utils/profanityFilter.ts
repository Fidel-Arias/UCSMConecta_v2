// Lista de palabras y patrones comunes de lenguaje ofensivo / obsceno para moderación
const OBSCENE_KEYWORDS = [
  'mierda',
  'carajo',
  'puta',
  'puto',
  'pendejo',
  'pendeja',
  'cojudo',
  'cojuda',
  'conchetumadre',
  'conchadesumadre',
  'ctm',
  'ptm',
  'hdp',
  'hijo de puta',
  'culiao',
  'maricon',
  'cabron',
  'cabrona',
  'idiota',
  'estupido',
  'estupida',
  'imbecil',
  'basura',
  'tarado',
  'tarada',
  'chucha',
  'cagada',
  'cagao',
  'cagon',
  'weon',
  'huevon',
  'huevona',
  'maldito',
  'maldita',
  'perra',
  'zorra',
  'mrd',
];

/**
 * Detecta si el texto contiene palabras consideradas potencialmente obscenas o inapropiadas
 */
export const checkIsInappropriate = (content: string | null | undefined): boolean => {
  if (!content) return false;
  const normalized = content
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, ''); // Remover tildes

  return OBSCENE_KEYWORDS.some((word) => {
    // Coincidencia por palabra completa o patrón de abreviación
    const regex = new RegExp(`\\b${word}\\b`, 'i');
    return regex.test(normalized) || normalized.includes(word);
  });
};

/**
 * Retorna las palabras detectadas para resaltarlas al moderador
 */
export const getMatchedProfanities = (content: string | null | undefined): string[] => {
  if (!content) return [];
  const normalized = content
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');

  return OBSCENE_KEYWORDS.filter((word) => {
    const regex = new RegExp(`\\b${word}\\b`, 'i');
    return regex.test(normalized) || normalized.includes(word);
  });
};
