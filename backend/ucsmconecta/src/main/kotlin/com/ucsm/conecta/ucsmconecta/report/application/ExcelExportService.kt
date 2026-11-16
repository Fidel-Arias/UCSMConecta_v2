package com.ucsm.conecta.ucsmconecta.report.application

import com.ucsm.conecta.ucsmconecta.report.api.dto.ConferenceDayReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.PresentationSessionReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.RefreshmentReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.ParticipantAttendanceReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.VotesReportResponse
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFCellStyle
import org.apache.poi.xssf.usermodel.XSSFColor
import org.apache.poi.xssf.usermodel.XSSFFont
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.springframework.stereotype.Service
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Service
class ExcelExportService {

    private val dateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ZoneId.of("America/Lima"))

    private val dateFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun exportDayAttendance(report: ConferenceDayReportResponse): ByteArray {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Asistencia por Día")

        val styles = createWorkbookStyles(workbook)

        // 1. Título institucional
        var rowIdx = 0
        val titleRow = sheet.createRow(rowIdx++)
        val titleCell = titleRow.createCell(0)
        titleCell.setCellValue("UCSM CONECTA - REPORTE DE ASISTENCIA POR DÍA")
        titleCell.cellStyle = styles.titleStyle

        val congressRow = sheet.createRow(rowIdx++)
        val congressCell = congressRow.createCell(0)
        congressCell.setCellValue("Congreso: ${report.congressName}")
        congressCell.cellStyle = styles.subtitleStyle

        rowIdx++ // Espacio

        // 2. Resumen de Días
        val summaryHeaderRow = sheet.createRow(rowIdx++)
        summaryHeaderRow.createCell(0).apply { setCellValue("Día / Fecha"); cellStyle = styles.headerStyle }
        summaryHeaderRow.createCell(1).apply { setCellValue("Total Asistencias"); cellStyle = styles.headerStyle }
        summaryHeaderRow.createCell(2).apply { setCellValue("Participantes Únicos"); cellStyle = styles.headerStyle }

        for (day in report.daysSummary) {
            val sRow = sheet.createRow(rowIdx++)
            sRow.createCell(0).apply { setCellValue(day.date.format(dateFormatter)); cellStyle = styles.dataStyleCenter }
            sRow.createCell(1).apply { setCellValue(day.totalAttendances.toDouble()); cellStyle = styles.dataStyleRight }
            sRow.createCell(2).apply { setCellValue(day.uniqueParticipants.toDouble()); cellStyle = styles.dataStyleRight }
        }

        val totalSummaryRow = sheet.createRow(rowIdx++)
        totalSummaryRow.createCell(0).apply { setCellValue("TOTAL GENERAL"); cellStyle = styles.totalStyle }
        totalSummaryRow.createCell(1).apply { setCellValue(report.totalAttendances.toDouble()); cellStyle = styles.totalStyleRight }
        totalSummaryRow.createCell(2).apply { setCellValue(report.totalUniqueParticipants.toDouble()); cellStyle = styles.totalStyleRight }

        rowIdx += 2 // Espacio

        // 3. Detalle de Asistencias
        val detailTitleRow = sheet.createRow(rowIdx++)
        detailTitleRow.createCell(0).apply { setCellValue("DETALLE DE MARCACIONES DE ASISTENCIA"); cellStyle = styles.sectionTitleStyle }

        val headers = listOf(
            "N°", "Fecha Día", "DNI / Documento", "Participante", "Correo",
            "Tipo", "Escuela Profesional", "Ponencia / Sesión", "Horario",
            "Hora Marcación", "Estado"
        )
        val headerRow = sheet.createRow(rowIdx++)
        headers.forEachIndexed { colIdx, title ->
            headerRow.createCell(colIdx).apply {
                setCellValue(title)
                cellStyle = styles.headerStyle
            }
        }

        report.attendances.forEachIndexed { index, att ->
            val dataRow = sheet.createRow(rowIdx++)
            val isEven = index % 2 == 0
            val rowStyle = if (isEven) styles.dataStyle else styles.dataStyleZebra
            val rowCenter = if (isEven) styles.dataStyleCenter else styles.dataStyleZebraCenter

            dataRow.createCell(0).apply { setCellValue((index + 1).toDouble()); cellStyle = rowCenter }
            dataRow.createCell(1).apply { setCellValue(att.conferenceDayDate.format(dateFormatter)); cellStyle = rowCenter }
            dataRow.createCell(2).apply { setCellValue(att.participantDocumentNumber); cellStyle = rowCenter }
            dataRow.createCell(3).apply { setCellValue(att.participantFullName); cellStyle = rowStyle }
            dataRow.createCell(4).apply { setCellValue(att.participantEmail ?: "-"); cellStyle = rowStyle }
            dataRow.createCell(5).apply { setCellValue(att.participantType); cellStyle = rowCenter }
            dataRow.createCell(6).apply { setCellValue(att.professionalSchool); cellStyle = rowStyle }
            dataRow.createCell(7).apply { setCellValue(att.presentationTitle); cellStyle = rowStyle }
            dataRow.createCell(8).apply { setCellValue(att.timeBlockFormatted); cellStyle = rowCenter }
            dataRow.createCell(9).apply { setCellValue(dateTimeFormatter.format(att.attendedAt)); cellStyle = rowCenter }
            dataRow.createCell(10).apply { setCellValue(att.status); cellStyle = rowCenter }
        }

        // Autoajustar ancho de columnas
        for (i in headers.indices) {
            sheet.autoSizeColumn(i)
            if (sheet.getColumnWidth(i) < 3200) {
                sheet.setColumnWidth(i, 3200)
            }
        }

        val out = ByteArrayOutputStream()
        workbook.write(out)
        workbook.close()
        return out.toByteArray()
    }

    fun exportSessionAttendance(report: PresentationSessionReportResponse): ByteArray {
        val workbook = XSSFWorkbook()
        val styles = createWorkbookStyles(workbook)

        // Hoja 1: Resumen de Sesiones
        val summarySheet = workbook.createSheet("Resumen por Sesión")
        var rowIdx = 0

        val titleRow = summarySheet.createRow(rowIdx++)
        titleRow.createCell(0).apply {
            setCellValue("UCSM CONECTA - REPORTE DE ASISTENCIA POR SESIÓN")
            cellStyle = styles.titleStyle
        }

        val congressRow = summarySheet.createRow(rowIdx++)
        congressRow.createCell(0).apply {
            setCellValue("Congreso: ${report.congressName}")
            cellStyle = styles.subtitleStyle
        }

        rowIdx++

        val sessionHeaders = listOf(
            "N°", "Ponencia", "Ubicación / Sala", "Capacidad", "Fecha", "Horario",
            "Inscritos", "Asistentes", "% Asistencia"
        )
        val sHeaderRow = summarySheet.createRow(rowIdx++)
        sessionHeaders.forEachIndexed { i, title ->
            sHeaderRow.createCell(i).apply {
                setCellValue(title)
                cellStyle = styles.headerStyle
            }
        }

        report.sessionsSummary.forEachIndexed { index, s ->
            val dataRow = summarySheet.createRow(rowIdx++)
            val isEven = index % 2 == 0
            val rowStyle = if (isEven) styles.dataStyle else styles.dataStyleZebra
            val rowCenter = if (isEven) styles.dataStyleCenter else styles.dataStyleZebraCenter
            val rowRight = if (isEven) styles.dataStyleRight else styles.dataStyleZebraRight

            dataRow.createCell(0).apply { setCellValue((index + 1).toDouble()); cellStyle = rowCenter }
            dataRow.createCell(1).apply { setCellValue(s.presentationTitle); cellStyle = rowStyle }
            dataRow.createCell(2).apply { setCellValue(s.locationName); cellStyle = rowStyle }
            dataRow.createCell(3).apply { setCellValue(s.locationCapacity?.toDouble() ?: 0.0); cellStyle = rowRight }
            dataRow.createCell(4).apply { setCellValue(s.conferenceDayDate.format(dateFormatter)); cellStyle = rowCenter }
            dataRow.createCell(5).apply { setCellValue(s.timeBlockFormatted); cellStyle = rowCenter }
            dataRow.createCell(6).apply { setCellValue(s.registeredCount.toDouble()); cellStyle = rowRight }
            dataRow.createCell(7).apply { setCellValue(s.attendedCount.toDouble()); cellStyle = rowRight }
            dataRow.createCell(8).apply { setCellValue("${String.format("%.1f", s.attendanceRatePercent)}%"); cellStyle = rowCenter }
        }

        val totalRow = summarySheet.createRow(rowIdx++)
        totalRow.createCell(0).apply { setCellValue("TOTAL"); cellStyle = styles.totalStyle }
        totalRow.createCell(1).apply { setCellValue("${report.totalSessions} Sesiones"); cellStyle = styles.totalStyle }
        totalRow.createCell(2).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        totalRow.createCell(3).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        totalRow.createCell(4).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        totalRow.createCell(5).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        totalRow.createCell(6).apply { setCellValue(report.totalRegistered.toDouble()); cellStyle = styles.totalStyleRight }
        totalRow.createCell(7).apply { setCellValue(report.totalAttended.toDouble()); cellStyle = styles.totalStyleRight }
        val overallRate = if (report.totalRegistered > 0) (report.totalAttended.toDouble() / report.totalRegistered * 100) else 0.0
        totalRow.createCell(8).apply { setCellValue("${String.format("%.1f", overallRate)}%"); cellStyle = styles.totalStyleCenter }

        for (i in sessionHeaders.indices) {
            summarySheet.autoSizeColumn(i)
            if (summarySheet.getColumnWidth(i) < 3200) summarySheet.setColumnWidth(i, 3200)
        }

        // Hoja 2: Detalle de Participantes
        val detailSheet = workbook.createSheet("Detalle de Asistentes")
        var dRowIdx = 0

        val dTitleRow = detailSheet.createRow(dRowIdx++)
        dTitleRow.createCell(0).apply {
            setCellValue("PADRÓN DETALLADO DE ASISTENTES POR SESIÓN")
            cellStyle = styles.titleStyle
        }
        dRowIdx++

        val detailHeaders = listOf(
            "N°", "DNI / Documento", "Participante", "Correo", "Tipo",
            "Escuela Profesional", "Ponencia / Sesión", "Hora de Asistencia", "Estado"
        )
        val dHeaderRow = detailSheet.createRow(dRowIdx++)
        detailHeaders.forEachIndexed { i, title ->
            dHeaderRow.createCell(i).apply {
                setCellValue(title)
                cellStyle = styles.headerStyle
            }
        }

        report.attendances.forEachIndexed { index, att ->
            val dataRow = detailSheet.createRow(dRowIdx++)
            val isEven = index % 2 == 0
            val rowStyle = if (isEven) styles.dataStyle else styles.dataStyleZebra
            val rowCenter = if (isEven) styles.dataStyleCenter else styles.dataStyleZebraCenter

            dataRow.createCell(0).apply { setCellValue((index + 1).toDouble()); cellStyle = rowCenter }
            dataRow.createCell(1).apply { setCellValue(att.participantDocumentNumber); cellStyle = rowCenter }
            dataRow.createCell(2).apply { setCellValue(att.participantFullName); cellStyle = rowStyle }
            dataRow.createCell(3).apply { setCellValue(att.participantEmail ?: "-"); cellStyle = rowStyle }
            dataRow.createCell(4).apply { setCellValue(att.participantType); cellStyle = rowCenter }
            dataRow.createCell(5).apply { setCellValue(att.professionalSchool); cellStyle = rowStyle }
            dataRow.createCell(6).apply { setCellValue(att.presentationTitle); cellStyle = rowStyle }
            dataRow.createCell(7).apply { setCellValue(dateTimeFormatter.format(att.attendedAt)); cellStyle = rowCenter }
            dataRow.createCell(8).apply { setCellValue(att.status); cellStyle = rowCenter }
        }

        for (i in detailHeaders.indices) {
            detailSheet.autoSizeColumn(i)
            if (detailSheet.getColumnWidth(i) < 3200) detailSheet.setColumnWidth(i, 3200)
        }

        val out = ByteArrayOutputStream()
        workbook.write(out)
        workbook.close()
        return out.toByteArray()
    }

    fun exportRefreshments(report: RefreshmentReportResponse): ByteArray {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Refrigerios Entregados")
        val styles = createWorkbookStyles(workbook)

        var rowIdx = 0
        val titleRow = sheet.createRow(rowIdx++)
        titleRow.createCell(0).apply {
            setCellValue("UCSM CONECTA - REPORTE DE REFRIGERIOS")
            cellStyle = styles.titleStyle
        }

        val congressRow = sheet.createRow(rowIdx++)
        congressRow.createCell(0).apply {
            setCellValue("Congreso: ${report.congressName}")
            cellStyle = styles.subtitleStyle
        }

        rowIdx++

        // Métricas resumen
        val kpiRow = sheet.createRow(rowIdx++)
        kpiRow.createCell(0).apply { setCellValue("Total Entregados:"); cellStyle = styles.totalStyle }
        kpiRow.createCell(1).apply { setCellValue(report.totalDelivered.toDouble()); cellStyle = styles.totalStyleRight }
        kpiRow.createCell(2).apply { setCellValue("Total Cancelados:"); cellStyle = styles.totalStyle }
        kpiRow.createCell(3).apply { setCellValue(report.totalCancelled.toDouble()); cellStyle = styles.totalStyleRight }
        kpiRow.createCell(4).apply { setCellValue("Beneficiarios Únicos:"); cellStyle = styles.totalStyle }
        kpiRow.createCell(5).apply { setCellValue(report.uniqueBeneficiaries.toDouble()); cellStyle = styles.totalStyleRight }

        rowIdx += 2

        val headers = listOf(
            "N°", "DNI / Documento", "Participante", "Correo",
            "Tipo", "Escuela Profesional", "Fecha y Hora de Entrega", "Estado"
        )
        val headerRow = sheet.createRow(rowIdx++)
        headers.forEachIndexed { i, title ->
            headerRow.createCell(i).apply {
                setCellValue(title)
                cellStyle = styles.headerStyle
            }
        }

        report.refreshments.forEachIndexed { index, ref ->
            val dataRow = sheet.createRow(rowIdx++)
            val isEven = index % 2 == 0
            val rowStyle = if (isEven) styles.dataStyle else styles.dataStyleZebra
            val rowCenter = if (isEven) styles.dataStyleCenter else styles.dataStyleZebraCenter

            dataRow.createCell(0).apply { setCellValue((index + 1).toDouble()); cellStyle = rowCenter }
            dataRow.createCell(1).apply { setCellValue(ref.participantDocumentNumber); cellStyle = rowCenter }
            dataRow.createCell(2).apply { setCellValue(ref.participantFullName); cellStyle = rowStyle }
            dataRow.createCell(3).apply { setCellValue(ref.participantEmail ?: "-"); cellStyle = rowStyle }
            dataRow.createCell(4).apply { setCellValue(ref.participantType); cellStyle = rowCenter }
            dataRow.createCell(5).apply { setCellValue(ref.professionalSchool); cellStyle = rowStyle }
            dataRow.createCell(6).apply { setCellValue(dateTimeFormatter.format(ref.deliveredAt)); cellStyle = rowCenter }
            dataRow.createCell(7).apply { setCellValue(ref.status); cellStyle = rowCenter }
        }

        for (i in headers.indices) {
            sheet.autoSizeColumn(i)
            if (sheet.getColumnWidth(i) < 3200) sheet.setColumnWidth(i, 3200)
        }

        val out = ByteArrayOutputStream()
        workbook.write(out)
        workbook.close()
        return out.toByteArray()
    }

    fun exportVotes(report: VotesReportResponse): ByteArray {
        val workbook = XSSFWorkbook()
        val styles = createWorkbookStyles(workbook)
        val sheet = workbook.createSheet("Votaciones por Ponencia")
        var rowIdx = 0

        sheet.createRow(rowIdx++).createCell(0).apply {
            setCellValue("UCSM CONECTA - REPORTE DE VOTACIONES POR PONENCIA")
            cellStyle = styles.titleStyle
        }
        sheet.createRow(rowIdx++).createCell(0).apply {
            setCellValue("Congreso: ${report.congressName}")
            cellStyle = styles.subtitleStyle
        }
        rowIdx++

        val headers = listOf(
            "N°", "Fecha", "Horario", "Ponencia", "Ubicación / Sala", "Asistentes", "Votos", "% Participación",
            "Promedio (1-5)", "1 estrella", "2 estrellas", "3 estrellas", "4 estrellas", "5 estrellas"
        )
        val headerRow = sheet.createRow(rowIdx++)
        headers.forEachIndexed { i, title ->
            headerRow.createCell(i).apply { setCellValue(title); cellStyle = styles.headerStyle }
        }

        report.sessions.forEachIndexed { index, s ->
            val row = sheet.createRow(rowIdx++)
            val even = index % 2 == 0
            val text = if (even) styles.dataStyle else styles.dataStyleZebra
            val center = if (even) styles.dataStyleCenter else styles.dataStyleZebraCenter
            val right = if (even) styles.dataStyleRight else styles.dataStyleZebraRight
            row.createCell(0).apply { setCellValue((index + 1).toDouble()); cellStyle = center }
            row.createCell(1).apply { setCellValue(s.conferenceDayDate.format(dateFormatter)); cellStyle = center }
            row.createCell(2).apply { setCellValue(s.timeBlockFormatted); cellStyle = center }
            row.createCell(3).apply { setCellValue(s.presentationTitle); cellStyle = text }
            row.createCell(4).apply { setCellValue(s.locationName); cellStyle = text }
            row.createCell(5).apply { setCellValue(s.attendedCount.toDouble()); cellStyle = right }
            row.createCell(6).apply { setCellValue(s.votesCount.toDouble()); cellStyle = right }
            row.createCell(7).apply { setCellValue("${String.format("%.1f", s.participationRatePercent)}%"); cellStyle = center }
            row.createCell(8).apply { if (s.averageScore != null) setCellValue(s.averageScore) else setCellValue("-"); cellStyle = right }
            listOf(s.distribution.score1, s.distribution.score2, s.distribution.score3, s.distribution.score4, s.distribution.score5)
                .forEachIndexed { i, n -> row.createCell(9 + i).apply { setCellValue(n.toDouble()); cellStyle = right } }
        }

        val t = report.total
        val total = sheet.createRow(rowIdx)
        total.createCell(0).apply { setCellValue("TOTAL"); cellStyle = styles.totalStyle }
        total.createCell(1).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        total.createCell(2).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        total.createCell(3).apply { setCellValue("${t.totalSessions} ponencias (${t.sessionsWithVotes} con votos)"); cellStyle = styles.totalStyle }
        total.createCell(4).apply { setCellValue("-"); cellStyle = styles.totalStyleCenter }
        total.createCell(5).apply { setCellValue(t.attendedCount.toDouble()); cellStyle = styles.totalStyleRight }
        total.createCell(6).apply { setCellValue(t.votesCount.toDouble()); cellStyle = styles.totalStyleRight }
        total.createCell(7).apply { setCellValue("${String.format("%.1f", t.participationRatePercent)}%"); cellStyle = styles.totalStyleCenter }
        total.createCell(8).apply { if (t.averageScore != null) setCellValue(t.averageScore) else setCellValue("-"); cellStyle = styles.totalStyleRight }
        listOf(t.distribution.score1, t.distribution.score2, t.distribution.score3, t.distribution.score4, t.distribution.score5)
            .forEachIndexed { i, n -> total.createCell(9 + i).apply { setCellValue(n.toDouble()); cellStyle = styles.totalStyleRight } }

        for (i in headers.indices) {
            sheet.autoSizeColumn(i)
            if (sheet.getColumnWidth(i) < 3200) sheet.setColumnWidth(i, 3200)
        }

        val out = ByteArrayOutputStream()
        workbook.write(out)
        workbook.close()
        return out.toByteArray()
    }

    private fun statusLabel(s: com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus) = when (s) {
        com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus.REGISTERED -> "INSCRITO"
        com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus.OBSERVED -> "OBSERVADO"
        com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus.SUSPENDED -> "SUSPENDIDO"
        com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus.CANCELLED -> "CANCELADO"
        com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus.COMPLETED -> "COMPLETADO"
    }

    fun exportParticipantAttendance(report: ParticipantAttendanceReportResponse): ByteArray {
        val workbook = XSSFWorkbook()
        val styles = createWorkbookStyles(workbook)
        val sheet = workbook.createSheet("Asistencias por Participante")
        var rowIdx = 0

        sheet.createRow(rowIdx++).createCell(0).apply {
            setCellValue("UCSM CONECTA - ASISTENCIAS POR PARTICIPANTE")
            cellStyle = styles.titleStyle
        }
        sheet.createRow(rowIdx++).createCell(0).apply {
            setCellValue("Congreso: ${report.congressName}")
            cellStyle = styles.subtitleStyle
        }
        rowIdx++

        val headers = listOf(
            "N°", "DNI", "Participante", "Correo", "Tipo", "Escuela", "Estado", "Inscripciones a ponencias", "Total asistencias",
            "Asistencias anuladas", "Primera asistencia", "Última asistencia"
        ) + report.days.map { "Asist. ${it.format(dateFormatter)}" }
        val headerRow = sheet.createRow(rowIdx++)
        headers.forEachIndexed { i, title ->
            headerRow.createCell(i).apply { setCellValue(title); cellStyle = styles.headerStyle }
        }

        report.participants.forEachIndexed { index, p ->
            val row = sheet.createRow(rowIdx++)
            val even = index % 2 == 0
            val text = if (even) styles.dataStyle else styles.dataStyleZebra
            val center = if (even) styles.dataStyleCenter else styles.dataStyleZebraCenter
            val right = if (even) styles.dataStyleRight else styles.dataStyleZebraRight
            row.createCell(0).apply { setCellValue((index + 1).toDouble()); cellStyle = center }
            row.createCell(1).apply { setCellValue(p.documentNumber); cellStyle = center }
            row.createCell(2).apply { setCellValue(p.fullName); cellStyle = text }
            row.createCell(3).apply { setCellValue(p.email ?: "-"); cellStyle = text }
            row.createCell(4).apply { setCellValue(p.participantType); cellStyle = text }
            row.createCell(5).apply { setCellValue(p.professionalSchool); cellStyle = text }
            row.createCell(6).apply { setCellValue(statusLabel(p.status)); cellStyle = center }
            row.createCell(7).apply { setCellValue(p.registrations.toDouble()); cellStyle = right }
            row.createCell(8).apply { setCellValue(p.attended.toDouble()); cellStyle = right }
            row.createCell(9).apply { setCellValue(p.cancelledAttendances.toDouble()); cellStyle = right }
            row.createCell(10).apply { setCellValue(p.firstAttendanceAt?.let { dateTimeFormatter.format(it) } ?: "-"); cellStyle = center }
            row.createCell(11).apply { setCellValue(p.lastAttendanceAt?.let { dateTimeFormatter.format(it) } ?: "-"); cellStyle = center }
            p.attendedByDay.forEachIndexed { i, n -> row.createCell(12 + i).apply { setCellValue(n.toDouble()); cellStyle = right } }
        }

        val t = report.total
        val total = sheet.createRow(rowIdx)
        total.createCell(0).apply { setCellValue("TOTAL"); cellStyle = styles.totalStyle }
        total.createCell(2).apply { setCellValue("${t.participants} participantes (${t.withAttendance} con asistencia)"); cellStyle = styles.totalStyle }
        total.createCell(8).apply { setCellValue(t.totalAttendances.toDouble()); cellStyle = styles.totalStyleRight }
        report.days.indices.forEach { i ->
            total.createCell(12 + i).apply { setCellValue(report.participants.sumOf { it.attendedByDay[i] }.toDouble()); cellStyle = styles.totalStyleRight }
        }

        for (i in headers.indices) {
            sheet.autoSizeColumn(i)
            if (sheet.getColumnWidth(i) < 3200) sheet.setColumnWidth(i, 3200)
        }
        sheet.createFreezePane(3, 4)

        val out = ByteArrayOutputStream()
        workbook.write(out)
        workbook.close()
        return out.toByteArray()
    }

    private data class WorkbookStyles(
        val titleStyle: XSSFCellStyle,
        val subtitleStyle: XSSFCellStyle,
        val sectionTitleStyle: XSSFCellStyle,
        val headerStyle: XSSFCellStyle,
        val dataStyle: XSSFCellStyle,
        val dataStyleCenter: XSSFCellStyle,
        val dataStyleRight: XSSFCellStyle,
        val dataStyleZebra: XSSFCellStyle,
        val dataStyleZebraCenter: XSSFCellStyle,
        val dataStyleZebraRight: XSSFCellStyle,
        val totalStyle: XSSFCellStyle,
        val totalStyleCenter: XSSFCellStyle,
        val totalStyleRight: XSSFCellStyle
    )

    private fun createWorkbookStyles(workbook: XSSFWorkbook): WorkbookStyles {
        // Fuentes
        val fontTitle = workbook.createFont().apply {
            fontName = "Calibri"
            fontHeightInPoints = 14
            bold = true
            color = IndexedColors.DARK_TEAL.index
        }

        val fontSubtitle = workbook.createFont().apply {
            fontName = "Calibri"
            fontHeightInPoints = 11
            bold = true
            color = IndexedColors.GREY_50_PERCENT.index
        }

        val fontHeader = workbook.createFont().apply {
            fontName = "Calibri"
            fontHeightInPoints = 10
            bold = true
            color = IndexedColors.WHITE.index
        }

        val fontData = workbook.createFont().apply {
            fontName = "Calibri"
            fontHeightInPoints = 10
        }

        val fontTotal = workbook.createFont().apply {
            fontName = "Calibri"
            fontHeightInPoints = 10
            bold = true
        }

        // Colores: Teal institucional (#0F766E) para header, #F1F5F9 para zebra
        val tealColor = XSSFColor(byteArrayOf(15.toByte(), 118.toByte(), 110.toByte()), null)
        val zebraColor = XSSFColor(byteArrayOf(241.toByte(), 245.toByte(), 249.toByte()), null)
        val totalColor = XSSFColor(byteArrayOf(226.toByte(), 232.toByte(), 240.toByte()), null)

        val titleStyle = workbook.createCellStyle().apply { setFont(fontTitle) }
        val subtitleStyle = workbook.createCellStyle().apply { setFont(fontSubtitle) }
        val sectionTitleStyle = workbook.createCellStyle().apply {
            setFont(workbook.createFont().apply {
                fontName = "Calibri"
                fontHeightInPoints = 11
                bold = true
            })
        }

        val headerStyle = workbook.createCellStyle().apply {
            setFont(fontHeader)
            setFillForegroundColor(tealColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            alignment = HorizontalAlignment.CENTER
            verticalAlignment = VerticalAlignment.CENTER
            borderBottom = BorderStyle.THIN
            borderTop = BorderStyle.THIN
            borderLeft = BorderStyle.THIN
            borderRight = BorderStyle.THIN
        }

        fun applyBorders(style: XSSFCellStyle) {
            style.borderBottom = BorderStyle.THIN
            style.borderTop = BorderStyle.THIN
            style.borderLeft = BorderStyle.THIN
            style.borderRight = BorderStyle.THIN
            style.bottomBorderColor = IndexedColors.GREY_25_PERCENT.index
            style.topBorderColor = IndexedColors.GREY_25_PERCENT.index
            style.leftBorderColor = IndexedColors.GREY_25_PERCENT.index
            style.rightBorderColor = IndexedColors.GREY_25_PERCENT.index
        }

        val dataStyle = workbook.createCellStyle().apply {
            setFont(fontData)
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val dataStyleCenter = workbook.createCellStyle().apply {
            setFont(fontData)
            alignment = HorizontalAlignment.CENTER
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val dataStyleRight = workbook.createCellStyle().apply {
            setFont(fontData)
            alignment = HorizontalAlignment.RIGHT
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val dataStyleZebra = workbook.createCellStyle().apply {
            setFont(fontData)
            setFillForegroundColor(zebraColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val dataStyleZebraCenter = workbook.createCellStyle().apply {
            setFont(fontData)
            setFillForegroundColor(zebraColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            alignment = HorizontalAlignment.CENTER
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val dataStyleZebraRight = workbook.createCellStyle().apply {
            setFont(fontData)
            setFillForegroundColor(zebraColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            alignment = HorizontalAlignment.RIGHT
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val totalStyle = workbook.createCellStyle().apply {
            setFont(fontTotal)
            setFillForegroundColor(totalColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val totalStyleCenter = workbook.createCellStyle().apply {
            setFont(fontTotal)
            setFillForegroundColor(totalColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            alignment = HorizontalAlignment.CENTER
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        val totalStyleRight = workbook.createCellStyle().apply {
            setFont(fontTotal)
            setFillForegroundColor(totalColor)
            fillPattern = FillPatternType.SOLID_FOREGROUND
            alignment = HorizontalAlignment.RIGHT
            verticalAlignment = VerticalAlignment.CENTER
            applyBorders(this)
        }

        return WorkbookStyles(
            titleStyle = titleStyle,
            subtitleStyle = subtitleStyle,
            sectionTitleStyle = sectionTitleStyle,
            headerStyle = headerStyle,
            dataStyle = dataStyle,
            dataStyleCenter = dataStyleCenter,
            dataStyleRight = dataStyleRight,
            dataStyleZebra = dataStyleZebra,
            dataStyleZebraCenter = dataStyleZebraCenter,
            dataStyleZebraRight = dataStyleZebraRight,
            totalStyle = totalStyle,
            totalStyleCenter = totalStyleCenter,
            totalStyleRight = totalStyleRight
        )
    }
}
