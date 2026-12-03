package com.grafik.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grafik.ui.UiState
import com.grafik.util.I18n

@Composable
fun FaqScreen(state: UiState) {
    val lang = state.language
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(I18n.t(lang, "faq"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        
        when(lang) {
            "en" -> {
                FaqItem("How to change brigade?", "Tap A, B, C, or D at the top of the main screen.")
                FaqItem("Can I change the schedule?", "Factory schedule is fixed for users. You can only add vacations and overtime.")
                FaqItem("How to add vacation?", "Go to 'Month' tab, tap a day and select 'Vacation'.")
                FaqItem("What is 'Year' mode?", "It expands the calendar to show all 12 months for quick overview.")
            }
            "pl" -> {
                FaqItem("Jak zmienić brygadę?", "Dotknij A, B, C lub D na górze głównego ekranu.")
                FaqItem("Czy mogę zmienić grafik?", "Grafik fabryczny jest stały dla użytkowników. Możesz dodawać tylko urlopy i nadgodziny.")
                FaqItem("Jak dodać urlop?", "Przejdź do zakładki 'Miesiąc', dotknij dnia i wybierz 'Urlop'.")
                FaqItem("Co to jest tryb 'Rok'?", "Rozszerza kalendarz, aby pokazać wszystkie 12 miesięcy dla szybkiego przeglądu.")
            }
            else -> {
                FaqItem("Як змінити бригаду?", "На головному екрані натисніть на одну з літер A, B, C, D зверху.")
                FaqItem("Чи можу я змінити графік?", "Для звичайних користувачів зміна фабричного графіку заборонена. Ви можете додавати лише відпустки та надурочні.")
                FaqItem("Як додати відпустку?", "Перейдіть у вкладку 'Місяць', натисніть на день і виберіть 'Відпустка'.")
                FaqItem("Що таке режим 'Рік'?", "Це режим, який показує календар на всі 12 місяців для швидкого огляду.")
            }
        }
    }
}

@Composable
private fun FaqItem(q: String, a: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = q, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(text = a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}
