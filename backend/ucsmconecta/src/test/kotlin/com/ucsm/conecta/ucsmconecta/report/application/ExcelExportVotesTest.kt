package com.ucsm.conecta.ucsmconecta.report.application

import com.ucsm.conecta.ucsmconecta.report.api.dto.SessionVotesDto
import com.ucsm.conecta.ucsmconecta.report.api.dto.VoteDistributionDto
import com.ucsm.conecta.ucsmconecta.report.api.dto.VotesReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.VotesTotalDto
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class ExcelExportVotesTest {

    private val d = VoteDistributionDto(0, 0, 0, 1, 3)
    private val report = VotesReportResponse(
        congressCode = UUID.randomUUID(), congressName = "Congreso de prueba",
        total = VotesTotalDto(2, 1, 17, 4, 4.75, 23.5, d),
        sessions = listOf(
            SessionVotesDto(UUID.randomUUID(), "Ponencia A", "Coliseo", LocalDate.of(2026, 11, 12), "14:00 - 15:00", 10, 4, 4.75, 40.0, d),
            SessionVotesDto(UUID.randomUUID(), "Ponencia sin votos", "Auditorio", LocalDate.of(2026, 11, 12), "16:30 - 17:30", 7, 0, null, 0.0, VoteDistributionDto(0, 0, 0, 0, 0))
        )
    )

    @Test
    fun `el Excel trae encabezados, una fila por ponencia y el total`() {
        val bytes = ExcelExportService().exportVotes(report)
        XSSFWorkbook(ByteArrayInputStream(bytes)).use { wb ->
            val sheet = wb.getSheet("Votaciones por Ponencia")!!
            assertEquals("Congreso: Congreso de prueba", sheet.getRow(1).getCell(0).stringCellValue)
            val header = sheet.getRow(3)
            assertEquals("Ponencia", header.getCell(3).stringCellValue)
            assertEquals("Promedio (1-5)", header.getCell(8).stringCellValue)
            assertEquals("5 estrellas", header.getCell(13).stringCellValue)

            val a = sheet.getRow(4)
            assertEquals("Ponencia A", a.getCell(3).stringCellValue)
            assertEquals(10.0, a.getCell(5).numericCellValue)
            assertEquals(4.0, a.getCell(6).numericCellValue)
            assertEquals("40.0%", a.getCell(7).stringCellValue.replace(',', '.'))
            assertEquals(4.75, a.getCell(8).numericCellValue)
            assertEquals(3.0, a.getCell(13).numericCellValue)

            assertEquals("-", sheet.getRow(5).getCell(8).stringCellValue)

            val total = sheet.getRow(6)
            assertEquals("TOTAL", total.getCell(0).stringCellValue)
            assertEquals(17.0, total.getCell(5).numericCellValue)
            assertEquals(4.0, total.getCell(6).numericCellValue)
            assertEquals(4.75, total.getCell(8).numericCellValue)
        }
    }
}
