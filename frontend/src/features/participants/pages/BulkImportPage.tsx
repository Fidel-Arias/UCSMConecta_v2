import React, { useState, useEffect } from 'react';
import { 
  FileSpreadsheet, 
  Upload, 
  CheckCircle2, 
  AlertTriangle, 
  Loader2, 
  Building2, 
  ArrowLeft, 
  Download, 
  HelpCircle,
  XCircle,
  FileCheck,
  Info,
  Key,
  Mail,
  UserCheck,
  School,
  Tag
} from 'lucide-react';
import { participantsApi } from '../api/participantsApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import { Congress } from '../../congresses/types/congressTypes';
import { ImportJobResponse, RowImportError, ImportedParticipantSummary } from '../types/participantTypes';
import { useNavigate } from 'react-router-dom';

export const BulkImportPage: React.FC = () => {
  const navigate = useNavigate();
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState('');
  
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [currentJob, setCurrentJob] = useState<ImportJobResponse | null>(null);
  const [isUploading, setIsUploading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [dragActive, setDragActive] = useState(false);

  // Tab de resultados (errores vs exitosos)
  const [activeResultTab, setActiveResultTab] = useState<'errors' | 'success'>('errors');

  const [participantTypes, setParticipantTypes] = useState<{ typeKey: string; description: string }[]>([]);

  useEffect(() => {
    loadCongresses();
    participantsApi
      .getParticipantTypes(true)
      .then((types) => setParticipantTypes(types.map((t: any) => ({ typeKey: t.typeKey, description: t.description }))))
      .catch((err) => console.error('Error al obtener tipos de participante:', err));
  }, []);

  const loadCongresses = async () => {
    try {
      const data = await congressesApi.getAllCongresses();
      const activeList = data.filter(c => c.isActive !== false);
      setCongresses(activeList);
      if (activeList.length > 0 && !selectedCongressCode) {
        setSelectedCongressCode(activeList[0].code);
      }
    } catch (err) {
      console.error('Error al obtener los congresos:', err);
    }
  };

  const selectedCongress = congresses.find((c) => c.code === selectedCongressCode);
  const schoolKey = selectedCongress?.professionalSchool?.schoolKey || (selectedCongress as any)?.professionalSchoolKey || 'EPIS';
  const schoolName = selectedCongress?.professionalSchool?.name || '';

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      if (!file.name.endsWith('.xlsx') && !file.name.endsWith('.xls') && !file.name.endsWith('.csv')) {
        setErrorMsg('Por favor selecciona un archivo con extensión .xlsx, .xls o .csv');
        setSelectedFile(null);
        return;
      }
      setSelectedFile(file);
      setErrorMsg(null);
    }
  };

  const handleDrag = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === 'dragenter' || e.type === 'dragover') {
      setDragActive(true);
    } else if (e.type === 'dragleave') {
      setDragActive(false);
    }
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      const file = e.dataTransfer.files[0];
      if (!file.name.endsWith('.xlsx') && !file.name.endsWith('.xls') && !file.name.endsWith('.csv')) {
        setErrorMsg('Por favor selecciona un archivo con extensión .xlsx, .xls o .csv');
        setSelectedFile(null);
        return;
      }
      setSelectedFile(file);
      setErrorMsg(null);
    }
  };

  const handleStartImport = async () => {
    if (!selectedCongressCode) {
      setErrorMsg('Debes seleccionar un congreso destino para la importación.');
      return;
    }
    if (!selectedFile) {
      setErrorMsg('Por favor selecciona un archivo Excel (.xlsx)');
      return;
    }

    try {
      setIsUploading(true);
      setErrorMsg(null);

      const jobResponse = await participantsApi.initiateBulkImport(selectedCongressCode, selectedFile);
      setCurrentJob(jobResponse);

      // Polling de estado del trabajo
      pollJobStatus(selectedCongressCode, jobResponse.jobId);
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || err.message || 'Error al iniciar la importación masiva.');
      setIsUploading(false);
    }
  };

  const pollJobStatus = (code: string, jobId: string) => {
    const interval = setInterval(async () => {
      try {
        const jobStatus = await participantsApi.getImportJobStatus(code, jobId);
        setCurrentJob(jobStatus);

        if (jobStatus.status === 'COMPLETED' || jobStatus.status === 'FAILED') {
          clearInterval(interval);
          setIsUploading(false);
          if (jobStatus.failureCount > 0) {
            setActiveResultTab('errors');
          } else {
            setActiveResultTab('success');
          }
        }
      } catch (e) {
        clearInterval(interval);
        setIsUploading(false);
      }
    }, 1500);
  };

  const typeKeyA = participantTypes[0]?.typeKey || 'ESTUDIANTE';
  const typeKeyB = participantTypes[1]?.typeKey || typeKeyA;

  const downloadSampleTemplate = () => {
    const csvContent =
      `DNI,Nombres,Apellido Paterno,Apellido Materno,Escuela Profesional,Email,Contraseña,Tipo de Participante\n` +
      `71234567,JUAN CARLOS,PEREZ,RODRIGUEZ,${schoolKey},juan.perez@ucsm.edu.pe,123456,${typeKeyA}\n` +
      `78901234,MARIA FE,SANCHEZ,QUISPE,${schoolKey},maria.sanchez@ucsm.edu.pe,Ucsm2026,${typeKeyB}\n`;

    const blob = new Blob(['\uFEFF' + csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.setAttribute('href', url);
    link.setAttribute('download', `Plantilla_Importacion_Participantes_${schoolKey}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  const calculatePercentage = () => {
    if (!currentJob || currentJob.totalRows === 0) return 0;
    return Math.min(100, Math.round((currentJob.processedRows / currentJob.totalRows) * 100));
  };

  return (
    <div className="space-y-6 max-w-5xl mx-auto animate-fade-in pb-12">
      {/* Navigation Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <button
            onClick={() => navigate('/participants')}
            className="inline-flex items-center gap-1.5 text-xs font-bold text-[#3EC4AB] hover:underline mb-2"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Volver al Padrón de Participantes</span>
          </button>
          <h1 className="text-2xl font-black tracking-tight text-slate-900 dark:text-white flex items-center gap-2.5">
            <FileSpreadsheet className="w-7 h-7 text-[#3EC4AB]" />
            Importación Masiva de Participantes (Excel .xlsx)
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Procesa e inscribe automáticamente cientos de participantes con hashing de contraseña y generación de acreditaciones QR en segundo plano.
          </p>
        </div>

        <button
          onClick={downloadSampleTemplate}
          className="px-4 py-2.5 bg-slate-100 hover:bg-slate-200 dark:bg-slate-800 dark:hover:bg-slate-700 text-slate-800 dark:text-slate-200 font-bold text-xs rounded-2xl transition-all border border-slate-200 dark:border-slate-700 flex items-center gap-2 shrink-0 shadow-sm"
        >
          <Download className="w-4 h-4 text-[#3EC4AB]" />
          <span>Descargar Plantilla (.csv / .xlsx)</span>
        </button>
      </div>

      {/* Selector de Congreso Destino */}
      <div className="bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
        <div className="flex items-center justify-between">
          <label className="text-xs font-black text-slate-400 uppercase tracking-wider flex items-center gap-2">
            <Building2 className="w-4 h-4 text-[#3EC4AB]" />
            <span>1. Seleccionar Congreso Destino</span>
          </label>

          {selectedCongress && (
            <span className="text-[11px] font-bold text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 px-3 py-1 rounded-full border border-emerald-500/20">
              Escuela Requerida: {schoolKey}{schoolName ? ` (${schoolName})` : ''}
            </span>
          )}
        </div>

        <select
          value={selectedCongressCode}
          onChange={(e) => setSelectedCongressCode(e.target.value)}
          disabled={isUploading}
          className="w-full px-4 py-3 rounded-2xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/80 text-slate-900 dark:text-white text-xs font-bold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
        >
          {congresses.map((c) => {
            const sKey = c.professionalSchool?.schoolKey || (c as any).professionalSchoolKey || 'EPIS';
            const sName = c.professionalSchool?.name ? ` - ${c.professionalSchool.name}` : '';
            return (
              <option key={c.code} value={c.code}>
                [{c.acronym}] {c.name} — (Escuela: {sKey}{sName})
              </option>
            );
          })}
        </select>
      </div>

      {/* Guía de Estructura de Campos del Archivo Excel */}
      <div className="bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-xs font-black text-slate-900 dark:text-white uppercase tracking-wider flex items-center gap-2">
            <Info className="w-4 h-4 text-[#3EC4AB]" />
            2. Especificación Formato de Columnas del Archivo (.xlsx)
          </h3>
          <span className="text-[11px] text-slate-400 font-semibold">
            8 Columnas en la Fila 1 (Cabecera)
          </span>
        </div>

        {/* Tabla Guía de Campos */}
        <div className="overflow-x-auto rounded-2xl border border-slate-100 dark:border-slate-800">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="bg-slate-50 dark:bg-slate-800/60 text-[10px] font-bold uppercase tracking-wider text-slate-400 border-b border-slate-200 dark:border-slate-800">
                <th className="p-3">Col.</th>
                <th className="p-3">Campo en Excel</th>
                <th className="p-3">Obligatorio</th>
                <th className="p-3">Ejemplo</th>
                <th className="p-3">Regla / Validación</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-[11px]">
              <tr>
                <td className="p-3 font-mono font-bold text-[#3EC4AB]">A (1)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white">DNI</td>
                <td className="p-3 font-bold text-rose-500">Sí</td>
                <td className="p-3 font-mono text-slate-600 dark:text-slate-300">71234567</td>
                <td className="p-3 text-slate-500">Exactamente 8 dígitos numéricos sin letras ni guiones.</td>
              </tr>
              <tr>
                <td className="p-3 font-mono font-bold text-[#3EC4AB]">B (2)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white">Nombres</td>
                <td className="p-3 font-bold text-rose-500">Sí</td>
                <td className="p-3 font-mono text-slate-600 dark:text-slate-300">JUAN CARLOS</td>
                <td className="p-3 text-slate-500">Nombres del participante. Se guardan en mayúsculas.</td>
              </tr>
              <tr>
                <td className="p-3 font-mono font-bold text-[#3EC4AB]">C (3)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white">Apellido Paterno</td>
                <td className="p-3 font-bold text-rose-500">Sí</td>
                <td className="p-3 font-mono text-slate-600 dark:text-slate-300">PEREZ</td>
                <td className="p-3 text-slate-500">Primer apellido del participante.</td>
              </tr>
              <tr>
                <td className="p-3 font-mono font-bold text-[#3EC4AB]">D (4)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white">Apellido Materno</td>
                <td className="p-3 text-slate-400 font-semibold">Opcional</td>
                <td className="p-3 font-mono text-slate-600 dark:text-slate-300">RODRIGUEZ</td>
                <td className="p-3 text-slate-500">Segundo apellido. Puede quedar en blanco si no tiene.</td>
              </tr>
              <tr className="bg-amber-500/5">
                <td className="p-3 font-mono font-bold text-amber-500">E (5)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white flex items-center gap-1">
                  Escuela Profesional
                  <School className="w-3.5 h-3.5 text-amber-500" />
                </td>
                <td className="p-3 font-bold text-rose-500">Sí</td>
                <td className="p-3 font-mono font-extrabold text-amber-600 dark:text-amber-400">{schoolKey}</td>
                <td className="p-3 text-amber-700 dark:text-amber-300 font-medium">
                  <strong>IMPORTANTE:</strong> Debe coincidir con la escuela del congreso (e.g. <code className="bg-amber-500/20 px-1 py-0.5 rounded font-mono">{schoolKey}</code>).
                </td>
              </tr>
              <tr>
                <td className="p-3 font-mono font-bold text-[#3EC4AB]">F (6)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white">Email</td>
                <td className="p-3 text-slate-400 font-semibold">Opcional</td>
                <td className="p-3 font-mono text-slate-600 dark:text-slate-300">juan.perez@ucsm.edu.pe</td>
                <td className="p-3 text-slate-500">Correo institucional o personal. Debe incluir '@'.</td>
              </tr>
              <tr>
                <td className="p-3 font-mono font-bold text-[#3EC4AB]">G (7)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white">Contraseña</td>
                <td className="p-3 font-bold text-rose-500">Sí</td>
                <td className="p-3 font-mono text-slate-600 dark:text-slate-300">123456</td>
                <td className="p-3 text-slate-500">Contraseña asignada al participante para el inicio de sesión app.</td>
              </tr>
              <tr className="bg-violet-500/5">
                <td className="p-3 font-mono font-bold text-violet-500">H (8)</td>
                <td className="p-3 font-bold text-slate-900 dark:text-white flex items-center gap-1">
                  Tipo de Participante
                  <Tag className="w-3.5 h-3.5 text-violet-500" />
                </td>
                <td className="p-3 text-slate-400 font-semibold">Opcional</td>
                <td className="p-3 font-mono font-extrabold text-violet-600 dark:text-violet-400">{typeKeyA}</td>
                <td className="p-3 text-slate-500">
                  Código o descripción del tipo. Si se deja vacío se asigna <strong>ESTUDIANTE</strong>. Valores válidos:{' '}
                  {participantTypes.length > 0
                    ? participantTypes.map((t) => (
                        <code key={t.typeKey} className="bg-violet-500/15 px-1 py-0.5 rounded font-mono mr-1">{t.typeKey}</code>
                      ))
                    : '—'}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        {/* Excel Preview Mockup Sheet */}
        <div className="space-y-2 pt-2">
          <span className="text-[11px] font-bold text-slate-400 uppercase tracking-wider block">
            Vista Previa de Estructura de la Hoja Excel:
          </span>
          <div className="overflow-x-auto rounded-2xl border border-slate-200 dark:border-slate-800 bg-slate-950 p-3 text-xs font-mono text-slate-300 shadow-inner">
            <div className="grid grid-cols-8 gap-2 pb-2 border-b border-slate-800 text-[10px] font-bold text-slate-500 uppercase">
              <span>[A] DNI</span>
              <span>[B] Nombres</span>
              <span>[C] Ap. Paterno</span>
              <span>[D] Ap. Materno</span>
              <span>[E] Escuela</span>
              <span>[F] Email</span>
              <span>[G] Contraseña</span>
              <span>[H] Tipo</span>
            </div>
            <div className="grid grid-cols-8 gap-2 py-1.5 text-[11px]">
              <span className="text-emerald-400 font-bold">71234567</span>
              <span>JUAN CARLOS</span>
              <span>PEREZ</span>
              <span className="text-slate-500">RODRIGUEZ</span>
              <span className="text-amber-400 font-bold">{schoolKey}</span>
              <span className="text-blue-400">juan.perez@ucsm.edu.pe</span>
              <span className="text-slate-400">123456</span>
              <span className="text-violet-400 font-bold">{typeKeyA}</span>
            </div>
            <div className="grid grid-cols-8 gap-2 py-1.5 text-[11px] border-t border-slate-900">
              <span className="text-emerald-400 font-bold">78901234</span>
              <span>MARIA FE</span>
              <span>SANCHEZ</span>
              <span className="text-slate-500">QUISPE</span>
              <span className="text-amber-400 font-bold">{schoolKey}</span>
              <span className="text-blue-400">maria.sanchez@ucsm.edu.pe</span>
              <span className="text-slate-400">Ucsm2026</span>
              <span className="text-violet-400 font-bold">{typeKeyB}</span>
            </div>
          </div>
        </div>
      </div>

      {/* Dropzone Container */}
      <div className="space-y-3">
        <label className="text-xs font-black text-slate-400 uppercase tracking-wider flex items-center gap-2">
          <Upload className="w-4 h-4 text-[#3EC4AB]" />
          <span>3. Cargar Archivo de Lista de Participantes</span>
        </label>

        <div
          onDragEnter={handleDrag}
          onDragOver={handleDrag}
          onDragLeave={handleDrag}
          onDrop={handleDrop}
          className={`bg-white dark:bg-slate-900 p-8 rounded-3xl border-2 border-dashed transition-all flex flex-col items-center justify-center text-center space-y-4 ${
            dragActive
              ? 'border-[#3EC4AB] bg-[#3EC4AB]/5'
              : selectedFile
              ? 'border-emerald-500/50 bg-emerald-500/5'
              : 'border-slate-200 dark:border-slate-800'
          }`}
        >
          <div className="p-4 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
            {selectedFile ? <FileCheck className="w-8 h-8 text-emerald-500" /> : <Upload className="w-8 h-8" />}
          </div>

          <div>
            <h3 className="font-extrabold text-base text-slate-900 dark:text-white">
              {selectedFile ? selectedFile.name : 'Arrastra tu archivo Excel aquí o haz clic en examinar'}
            </h3>
            <p className="text-xs text-slate-400 mt-1">
              {selectedFile
                ? `Tamaño: ${(selectedFile.size / 1024).toFixed(1)} KB — Listo para procesar`
                : 'Formatos soportados: .xlsx, .xls, .csv (Soporta hasta 5,000 participantes por carga)'}
            </p>
          </div>

          <input
            type="file"
            accept=".xlsx, .xls, .csv"
            onChange={handleFileChange}
            className="hidden"
            id="file-upload"
          />

          <div className="flex items-center gap-3 pt-2">
            <label
              htmlFor="file-upload"
              className="px-5 py-2.5 bg-slate-100 hover:bg-slate-200 dark:bg-slate-800 dark:hover:bg-slate-700 text-slate-800 dark:text-slate-200 font-bold text-xs rounded-2xl cursor-pointer transition-colors border border-slate-200 dark:border-slate-700"
            >
              Seleccionar Archivo Excel
            </label>

            <button
              onClick={handleStartImport}
              disabled={!selectedFile || isUploading || !selectedCongressCode}
              className="px-6 py-2.5 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-black text-xs rounded-2xl shadow-lg shadow-[#3EC4AB]/20 disabled:opacity-40 disabled:cursor-not-allowed transition-all flex items-center gap-2"
            >
              {isUploading ? <Loader2 className="w-4 h-4 animate-spin" /> : null}
              <span>{isUploading ? 'Procesando Excel...' : 'Iniciar Importación Masiva'}</span>
            </button>
          </div>
        </div>
      </div>

      {errorMsg && (
        <div className="p-4 rounded-2xl bg-rose-500/10 border border-rose-500/20 text-rose-500 text-xs font-bold flex items-center gap-2">
          <AlertTriangle className="w-4 h-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      )}

      {/* Monitor de Estado del Trabajo */}
      {currentJob && (
        <div className="bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200 dark:border-slate-800 space-y-6 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs font-black uppercase tracking-wider text-slate-400 flex items-center gap-2">
              <Loader2 className={`w-4 h-4 ${currentJob.status === 'PROCESSING' ? 'animate-spin text-[#3EC4AB]' : ''}`} />
              Estado del Trabajo #{currentJob.jobId.slice(0, 8)}
            </span>
            <span
              className={`px-3 py-1 rounded-full text-xs font-black uppercase tracking-wider ${
                currentJob.status === 'COMPLETED'
                  ? 'bg-emerald-500/10 text-emerald-500 border border-emerald-500/20'
                  : currentJob.status === 'FAILED'
                  ? 'bg-rose-500/10 text-rose-500 border border-rose-500/20'
                  : 'bg-blue-500/10 text-blue-500 border border-blue-500/20'
              }`}
            >
              {currentJob.status === 'PROCESSING'
                ? 'Procesando...'
                : currentJob.status === 'COMPLETED'
                ? 'Completado'
                : 'Fallido'}
            </span>
          </div>

          <div className="space-y-2">
            <div className="flex justify-between text-xs font-bold">
              <span className="text-slate-700 dark:text-slate-300">
                Progreso: {currentJob.processedRows} de {currentJob.totalRows || 'calculando...'} filas procesadas
              </span>
              <span className="text-[#3EC4AB] font-black">{calculatePercentage()}%</span>
            </div>

            <div className="w-full bg-slate-100 dark:bg-slate-800 h-3 rounded-full overflow-hidden p-0.5">
              <div
                className="bg-[#3EC4AB] h-full rounded-full transition-all duration-300 shadow-sm"
                style={{ width: `${calculatePercentage()}%` }}
              />
            </div>
          </div>

          {/* Metric Badges */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="p-4 rounded-2xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-600 dark:text-emerald-400 font-bold text-xs flex items-center justify-between">
              <div className="flex items-center gap-2">
                <CheckCircle2 className="w-5 h-5" />
                <span>Inscritos Exitosamente</span>
              </div>
              <span className="text-lg font-black">{currentJob.successCount}</span>
            </div>

            <div className="p-4 rounded-2xl bg-rose-500/10 border border-rose-500/20 text-rose-500 font-bold text-xs flex items-center justify-between">
              <div className="flex items-center gap-2">
                <XCircle className="w-5 h-5" />
                <span>Errores / Rechazados</span>
              </div>
              <span className="text-lg font-black">{currentJob.failureCount}</span>
            </div>
          </div>

          {/* Results Tabs & Detail Tables */}
          <div className="space-y-4 pt-2 border-t border-slate-100 dark:border-slate-800">
            <div className="flex items-center gap-2 border-b border-slate-200 dark:border-slate-800">
              <button
                onClick={() => setActiveResultTab('errors')}
                className={`pb-3 px-4 text-xs font-bold transition-all relative ${
                  activeResultTab === 'errors'
                    ? 'text-rose-500 border-b-2 border-rose-500'
                    : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-200'
                }`}
              >
                Errores Detectados ({currentJob.errors?.length || 0})
              </button>

              <button
                onClick={() => setActiveResultTab('success')}
                className={`pb-3 px-4 text-xs font-bold transition-all relative ${
                  activeResultTab === 'success'
                    ? 'text-[#3EC4AB] border-b-2 border-[#3EC4AB]'
                    : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-200'
                }`}
              >
                Inscritos Exitosamente ({currentJob.importedParticipants?.length || 0})
              </button>
            </div>

            {/* Content for Errors Tab */}
            {activeResultTab === 'errors' && (
              <div>
                {!currentJob.errors || currentJob.errors.length === 0 ? (
                  <div className="py-8 text-center text-xs text-slate-400 italic">
                    🎉 No se registraron errores de validación en este proceso.
                  </div>
                ) : (
                  <div className="overflow-x-auto rounded-2xl border border-slate-200 dark:border-slate-800">
                    <table className="w-full text-left text-xs border-collapse">
                      <thead>
                        <tr className="bg-slate-50 dark:bg-slate-800/60 border-b border-slate-200 dark:border-slate-800 text-[10px] font-bold text-slate-400 uppercase tracking-wider">
                          <th className="p-3">Fila #</th>
                          <th className="p-3">DNI / Documento</th>
                          <th className="p-3">Código Error</th>
                          <th className="p-3">Detalle del Error</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-xs">
                        {currentJob.errors.map((err: RowImportError, idx) => (
                          <tr key={idx} className="hover:bg-rose-500/5">
                            <td className="p-3 font-mono font-bold text-slate-500">#{err.rowNumber + 1}</td>
                            <td className="p-3 font-mono font-bold text-slate-900 dark:text-white">
                              {err.documentNumber || '—'}
                            </td>
                            <td className="p-3">
                              <span className="px-2 py-0.5 rounded-md text-[10px] font-bold bg-rose-500/10 text-rose-500 font-mono">
                                {err.errorCode}
                              </span>
                            </td>
                            <td className="p-3 font-medium text-rose-600 dark:text-rose-400">{err.message}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            )}

            {/* Content for Success Tab */}
            {activeResultTab === 'success' && (
              <div>
                {!currentJob.importedParticipants || currentJob.importedParticipants.length === 0 ? (
                  <div className="py-8 text-center text-xs text-slate-400 italic">
                    No hay participantes inscritos registrados todavía.
                  </div>
                ) : (
                  <div className="overflow-x-auto rounded-2xl border border-slate-200 dark:border-slate-800">
                    <table className="w-full text-left text-xs border-collapse">
                      <thead>
                        <tr className="bg-slate-50 dark:bg-slate-800/60 border-b border-slate-200 dark:border-slate-800 text-[10px] font-bold text-slate-400 uppercase tracking-wider">
                          <th className="p-3">Fila #</th>
                          <th className="p-3">DNI / Doc</th>
                          <th className="p-3">Participante</th>
                          <th className="p-3">Correo Electronico</th>
                          <th className="p-3 text-right">Código Matrícula</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-xs">
                        {currentJob.importedParticipants.map((p: ImportedParticipantSummary, idx) => (
                          <tr key={idx} className="hover:bg-emerald-500/5">
                            <td className="p-3 font-mono font-bold text-slate-500">#{p.rowNumber + 1}</td>
                            <td className="p-3 font-mono font-bold text-slate-900 dark:text-white">{p.documentNumber}</td>
                            <td className="p-3 font-bold text-slate-800 dark:text-slate-200">{p.fullName}</td>
                            <td className="p-3 font-mono text-slate-500 text-[11px]">{p.email || '—'}</td>
                            <td className="p-3 font-mono text-right text-[#3EC4AB] font-bold text-[10px]">
                              {p.participantCongressCode.slice(0, 8)}...
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
