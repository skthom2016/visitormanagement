package com.example.visitormanagement.util

import android.content.Context
import com.example.visitormanagement.domain.model.Visitor
import dagger.hilt.android.qualifiers.ApplicationContext
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExcelArchiver @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun createArchive(
        visitors: List<Visitor>,
        archiveName: String,
        includePhotos: Boolean = true
    ): Result<File> {
        return try {
            val workbook = XSSFWorkbook()
            val sheet = workbook.createSheet("Visitors Archive")

            val headerStyle = createHeaderStyle(workbook)
            createHeader(sheet, headerStyle, includePhotos)
            fillData(sheet, visitors, includePhotos)

            for (i in 0 until sheet.getRow(0).lastCellNum) {
                sheet.autoSizeColumn(i)
            }

            val file = saveWorkbook(workbook, archiveName)
            workbook.close()

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createHeaderStyle(workbook: Workbook): CellStyle {
        return workbook.createCellStyle().apply {
            fillForegroundColor = IndexedColors.LIGHT_BLUE.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
            alignment = HorizontalAlignment.CENTER
            borderBottom = BorderStyle.THIN

            val font = workbook.createFont()
            font.bold = true
            font.color = IndexedColors.WHITE.index
            setFont(font)
        }
    }

    private fun createHeader(sheet: Sheet, style: CellStyle, includePhotos: Boolean) {
        val headerRow = sheet.createRow(0)
        val headers = mutableListOf(
            "S.No", "Date", "Time", "Visitor Name", "Phone",
            "ID Type", "ID Number", "Purpose",
            "Destination Type", "Destination",
            "Check-out Time", "Duration (mins)",
            "Expected Duration", "Escort Required"
        )

        if (includePhotos) {
            headers.add("Photo URL")
            headers.add("Exit Photo URL")
        }

        headers.add("Synced to Cloud")

        headers.forEachIndexed { index, header ->
            headerRow.createCell(index).apply {
                setCellValue(header)
                cellStyle = style
            }
        }
    }

    private fun fillData(sheet: Sheet, visitors: List<Visitor>, includePhotos: Boolean) {
        visitors.forEachIndexed { index, visitor ->
            val row = sheet.createRow(index + 1)
            var cellIndex = 0

            row.createCell(cellIndex++).setCellValue((index + 1).toDouble())
            row.createCell(cellIndex++).setCellValue(formatDate(visitor.checkInTime))
            row.createCell(cellIndex++).setCellValue(formatTime(visitor.checkInTime))
            row.createCell(cellIndex++).setCellValue(visitor.visitorName)
            row.createCell(cellIndex++).setCellValue(visitor.phoneNumber ?: "-")
            row.createCell(cellIndex++).setCellValue(visitor.idType?.displayName ?: "-")
            row.createCell(cellIndex++).setCellValue(visitor.idNumber ?: "-")
            row.createCell(cellIndex++).setCellValue(visitor.purpose ?: "-")
            row.createCell(cellIndex++).setCellValue(visitor.destination.type.displayName)
            row.createCell(cellIndex++).setCellValue(visitor.destination.name)
            row.createCell(cellIndex++).setCellValue(
                visitor.checkOutTime?.let { formatTime(it) } ?: "Still on premises"
            )

            val duration = if (visitor.checkOutTime != null) {
                ((visitor.checkOutTime - visitor.checkInTime) / (1000 * 60)).toDouble()
            } else 0.0
            row.createCell(cellIndex++).setCellValue(duration)

            row.createCell(cellIndex++).setCellValue(visitor.expectedDuration ?: "-")
            row.createCell(cellIndex++).setCellValue(if (visitor.escortRequired) "Yes" else "No")

            if (includePhotos) {
                row.createCell(cellIndex++).setCellValue(visitor.photoPath ?: "-")
                row.createCell(cellIndex++).setCellValue(visitor.exitPhotoPath ?: "-")
            }

            row.createCell(cellIndex++).setCellValue(if (visitor.isSynced) "Yes" else "No")
        }
    }

    private fun saveWorkbook(workbook: Workbook, archiveName: String): File {
        val archivesDir = File(context.getExternalFilesDir(null), "archives")
        if (!archivesDir.exists()) archivesDir.mkdirs()

        val fileName = if (archiveName.endsWith(".xlsx")) archiveName else "$archiveName.xlsx"
        val file = File(archivesDir, fileName)

        FileOutputStream(file).use { workbook.write(it) }
        return file
    }

    private fun formatDate(timestamp: Long): String {
        val formatter = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault())
        return formatter.format(Date(timestamp))
    }

    private fun formatTime(timestamp: Long): String {
        val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return formatter.format(Date(timestamp))
    }
}
