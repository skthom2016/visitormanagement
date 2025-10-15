package com.example.visitormanagement.data.local

import com.example.visitormanagement.data.local.dao.DestinationDao
import com.example.visitormanagement.data.local.entity.DestinationEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabasePopulator @Inject constructor(
    private val destinationDao: DestinationDao
) {
    suspend fun populateSampleData() {
        // Insert sample plots
        val plots = listOf(
            DestinationEntity("P001", "plot", "Plot 101", "Block A, Near Main Gate"),
            DestinationEntity("P002", "plot", "Plot 102", "Block A, Corner Plot"),
            DestinationEntity("P003", "plot", "Plot 201", "Block B, First Floor"),
            DestinationEntity("P004", "plot", "Plot 202", "Block B, Second Floor"),
            DestinationEntity("P005", "plot", "Plot 301", "Block C, Near Park"),
            DestinationEntity("P006", "plot", "Plot 302", "Block C, Garden View"),
            DestinationEntity("P007", "plot", "Plot 401", "Block D, Penthouse"),
            DestinationEntity("P008", "plot", "Plot 402", "Block D, Corner Unit")
        )

        // Insert sample residents
        val residents = listOf(
            DestinationEntity("R001", "resident", "John Smith", "Plot 101, Block A"),
            DestinationEntity("R002", "resident", "Sarah Johnson", "Plot 102, Block A"),
            DestinationEntity("R003", "resident", "Michael Brown", "Plot 201, Block B"),
            DestinationEntity("R004", "resident", "Emily Davis", "Plot 202, Block B"),
            DestinationEntity("R005", "resident", "David Wilson", "Plot 301, Block C"),
            DestinationEntity("R006", "resident", "Jennifer Garcia", "Plot 302, Block C"),
            DestinationEntity("R007", "resident", "Robert Martinez", "Plot 401, Block D"),
            DestinationEntity("R008", "resident", "Lisa Anderson", "Plot 402, Block D")
        )

        // Insert sample offices
        val offices = listOf(
            DestinationEntity("O001", "office", "Admin Office", "Ground Floor, Main Building"),
            DestinationEntity("O002", "office", "Security Office", "Gate No. 1"),
            DestinationEntity("O003", "office", "Maintenance Office", "Block A, Ground Floor"),
            DestinationEntity("O004", "office", "Accounts Office", "First Floor, Main Building"),
            DestinationEntity("O005", "office", "Manager Office", "Second Floor, Main Building"),
            DestinationEntity("O006", "office", "Reception", "Ground Floor, Lobby")
        )

        // Insert all destinations
        destinationDao.insertAll(plots + residents + offices)
    }
}
