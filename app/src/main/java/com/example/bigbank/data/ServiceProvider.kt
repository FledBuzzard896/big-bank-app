package com.example.bigbank.data

data class ServiceProvider(
    val id: String,
    val name: String,       // название услуги или магазина
    val category: String    // категория для бюджета и аналитики
)

object ServicesList {
    val providers = listOf(
        // Коммунальные и госуслуги
        ServiceProvider("1", "ЖКХ (Квартплата)", "Коммунальные услуги"),
        ServiceProvider("2", "Электроэнергия", "Коммунальные услуги"),
        ServiceProvider("3", "Мобильная связь", "Связь"),
        ServiceProvider("4", "Транспортный налог", "Налоги"),
        ServiceProvider("5", "Штраф ГИБДД", "Штрафы"),

        // Продукты
        ServiceProvider("6", "Пятерочка", "Продукты"),
        ServiceProvider("7", "Перекресток", "Продукты"),
        ServiceProvider("8", "Магнит", "Продукты"),
        ServiceProvider("9", "ВкусВилл", "Продукты"),

        // Транспорт
        ServiceProvider("10", "Яндекс Такси", "Транспорт"),
        ServiceProvider("11", "Метро", "Транспорт"),

        // Развлечения
        ServiceProvider("12", "КиноПарк", "Развлечения"),
        ServiceProvider("13", "Вкусно и точка", "Развлечения")
    )
}