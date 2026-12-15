package com.bunker.onpulse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "ru" }

private val english = mapOf(
    "Пользовательский фон" to "Custom background",
    "Разрешить работу в фоне?" to "Allow background activity?",
    "Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора." to "Android may restrict OnPulse in the background or when the screen is locked. Allow unrestricted battery use to help keep the VPN connected. This may slightly increase battery usage.",
    "НАСТРОИТЬ" to "SET UP", "ПОЗЖЕ" to "LATER",
    "СЕРВЕР ВЫХОДА" to "EXIT SERVER", "АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА" to "AUTO-SELECT BEST SERVER",
    "ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ" to "SECURE TUNNEL ACTIVE",
    "СОХРАНИТЬ ЛОГИ В TXT" to "SAVE LOGS AS TXT",
    "СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ" to "COPY DIAGNOSTIC LOGS",
    "Измерение через активный VPN-туннель" to "Test through the active VPN tunnel",
    "Сначала подключи VPN — иначе измерение будет не через туннель." to "Connect to the VPN first so the test runs through the tunnel.",
    "Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно." to "The test uses real HTTP downloads and uploads. Results are not simulated.",
    "Удалить подписку?" to "Delete subscription?", "Удалить сервер?" to "Delete server?", "УДАЛИТЬ" to "DELETE", "ОТМЕНА" to "CANCEL",
    "СЕРВЕРЫ" to "SERVERS", "Поиск сервера" to "Search servers",
    "Название, страна, адрес, протокол" to "Name, country, address, protocol",
    "ПРОВЕРИТЬ СЕРВЕРЫ" to "CHECK SERVERS", "ПУСК · ВЫБРАННЫЙ СЕРВЕР" to "CONNECT · SELECTED SERVER",
    "Выбери сервер, который прошёл проверку, чтобы запустить его вручную." to "Select a server that passed the check to connect manually.",
    "Подписок пока нет." to "No subscriptions yet.", "ОБН." to "REFRESH",
    "Название группы" to "Group name", "Например, Основная" to "For example, Main",
    "Ссылка на подписку" to "Subscription URL", "ОБНОВИТЬ" to "UPDATE",
    "Пока нет серверов" to "No servers yet.",
    "Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве." to "Import a file with server links or a Base64 subscription. Servers are saved on this device.",
    "ИМПОРТ КОНФИГУРАЦИЙ" to "IMPORT CONFIGURATIONS",
    "По этому фильтру серверов нет. Измени поиск или выбери «Все». " to "No servers match this filter. Change the search or select All.",
    "ЕЩЁ НЕ ПРОВЕРЕН" to "NOT CHECKED YET", "ДОБАВИТЬ КОНФИГУРАЦИИ" to "ADD CONFIGURATIONS",
    "СЕРВИСЫ ПРОВЕРКИ" to "CHECK SERVICES",
    "Выбери сайты для проверки через VPN. Сервер считается доступным, если отвечает хотя бы один выбранный сервис." to "Choose websites to test through the VPN. A server is considered reachable if at least one selected service responds.",
    "ВЫБРАТЬ ВСЁ" to "SELECT ALL", "БАЗОВЫЕ" to "ESSENTIAL",
    "МАГАЗИНЫ" to "SHOPPING", "СОЦСЕТИ" to "SOCIAL",
    "ВИДЕО / МУЗЫКА" to "VIDEO / MUSIC", "ОТКЛЮЧИТЬ ВСЁ" to "DISABLE ALL",
    "ДОБАВИТЬ СВОЙ САЙТ" to "ADD CUSTOM WEBSITE", "Название" to "Name",
    "Например, мой сервис" to "For example, my service", "HTTPS-адрес" to "HTTPS address",
    "ДОБАВИТЬ СЕРВИС" to "ADD SERVICE",
    "Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает." to "The check sends an HTTP GET request through the tested server. HTTP 2xx–4xx responses count as reachable: a site may return 403 due to its protection while the connection still works.",
    "МАРШРУТИЗАЦИЯ" to "ROUTING", "Какие приложения направлять через VPN." to "Choose which apps use the VPN.",
    "Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении." to "Choose which apps use the VPN. Changes apply on the next connection.",
    "Найти приложение" to "Find an app", "АДРЕС ПРОВЕРКИ ПИНГА" to "PING CHECK ADDRESS",
    "Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки." to "This HTTPS address is checked through each server and is used to calculate latency.",
    "СОХРАНИТЬ" to "SAVE", "СБРОСИТЬ" to "RESET", "ОФОРМЛЕНИЕ" to "APPEARANCE",
    "Выбери цвет интерфейса" to "Choose interface color", "СВОЙ ЦВЕТ АКЦЕНТА" to "CUSTOM ACCENT COLOR",
    "Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок." to "Enter any HEX color to change buttons, indicators and highlights.",
    "ФОНОВОЕ ИЗОБРАЖЕНИЕ" to "BACKGROUND IMAGE", "СБРОСИТЬ ФОН" to "RESET BACKGROUND",
    "Готовые темы можно оставить как основу и менять цвет акцента отдельно." to "Keep a preset theme and customize its accent color separately.",
    "ЯЗЫК ПРИЛОЖЕНИЯ" to "APP LANGUAGE", "Системный язык" to "System language",
    "Главная" to "Home", "Серверы" to "Servers", "Маршрут" to "Routing", "Спидтест" to "Speed test", "Настройки" to "Settings", "ПРОВЕРЕНО СЕРВЕРОВ" to "SERVERS CHECKED",
    "Все" to "All", "Живые" to "Live", "Проблемные" to "Issues", "Не проверены" to "Unchecked",
    "Сервер не выбран" to "No server selected", "Активный сервер" to "Active server",
    "ПОДКЛЮЧЕНО" to "CONNECTED", "ПРОВЕРКА" to "CHECKING", "ЗАПУСК" to "STARTING", "НЕ ПОДКЛЮЧЕНО" to "DISCONNECTED",
    "ЗАЩИТА АКТИВНА" to "PROTECTION ACTIVE", "ПОИСК СТАБИЛЬНОГО СЕРВЕРА" to "FINDING A STABLE SERVER",
    "УСТАНАВЛИВАЕМ ТУННЕЛЬ" to "STARTING TUNNEL", "НАЖМИ ДЛЯ ПОДКЛЮЧЕНИЯ" to "TAP TO CONNECT",
    "ПОДПИСКИ" to "SUBSCRIPTIONS", "Свернуть управление" to "Collapse controls", "Управление источниками" to "Manage sources",
    "ОТКЛЮЧЕНА · не участвует в авто-выборе" to "DISABLED · excluded from auto-select", "Ещё не обновлялась" to "Not updated yet",
    "АВТООБНОВЛЕНИЕ" to "AUTOMATIC REFRESH",
    "Только при доступной сети · без постоянного фонового опроса" to "Only with network access · no constant background polling",
    "КАЖДЫЕ" to "EVERY", "Ч" to "H",
    "Поделиться подпиской" to "Share subscription", "Переименовать подписку" to "Rename subscription", "ВКЛ" to "ON", "ВЫКЛ" to "OFF", "ЗАГРУЗКА…" to "LOADING…", "ДОБАВИТЬ" to "ADD",
    "Локальные конфигурации" to "Local configurations", "НЕДОСТУПЕН" to "UNAVAILABLE",
    "ИДЁТ ТЕСТ…" to "TESTING…", "ЗАПУСТИТЬ SPEED TEST" to "RUN SPEED TEST",
    "Все приложения через VPN" to "All apps through VPN", "Только выбранные через VPN" to "Only selected apps through VPN",
    "Все через VPN, кроме выбранных" to "All apps through VPN except selected", "Сначала выбери хотя бы одно приложение ниже." to "Select at least one app below first.",
    "СКРЫТЬ СПИСОК ПРИЛОЖЕНИЙ" to "HIDE APP LIST", "ВЫБРАНО" to "SELECTED", "ПРИМЕНИТЬ" to "APPLY",
    "ОБНОВЛЕНИЕ ONPULSE" to "ONPULSE UPDATE",
    "Проверка новых версий и установка без удаления приложения и потери настроек." to "Check for new versions and install without removing the app or losing settings.",
    "Проверяю обновления…" to "Checking for updates…",
    "Установлена последняя версия." to "You have the latest version.",
    "Доступна версия" to "Version available",
    "Загружаю APK…" to "Downloading APK…",
    "СКАЧАТЬ ОБНОВЛЕНИЕ" to "DOWNLOAD UPDATE",
    "Версия" to "Version",
    "загружена и проверена." to "downloaded and verified.",
    "УСТАНОВИТЬ ОБНОВЛЕНИЕ" to "INSTALL UPDATE",
    "Android попросит подтвердить установку. Настройки и подписки сохраняются." to "Android will ask you to confirm installation. Your settings and subscriptions will be kept.",
    "ПРОВЕРИТЬ ЕЩЁ РАЗ" to "CHECK AGAIN"
)

private val german = mapOf(
    "Пользовательский фон" to "Benutzerdefinierter Hintergrund",
    "Разрешить работу в фоне?" to "Hintergrundaktivität erlauben?",
    "Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора." to "Android kann OnPulse im Hintergrund oder bei gesperrtem Bildschirm einschränken. Erlaube uneingeschränkte Akkunutzung, damit die VPN-Verbindung bestehen bleibt. Dadurch kann der Akkuverbrauch leicht steigen.",
    "НАСТРОИТЬ" to "EINSTELLEN", "ПОЗЖЕ" to "SPÄTER",
    "СЕРВЕР ВЫХОДА" to "AUSGANGSSERVER", "АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА" to "BESTEN SERVER AUTOMATISCH WÄHLEN",
    "ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ" to "SICHERER TUNNEL AKTIV",
    "СОХРАНИТЬ ЛОГИ В TXT" to "PROTOKOLLE ALS TXT SPEICHERN",
    "СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ" to "DIAGNOSEPROTOKOLLE KOPIEREN",
    "Измерение через активный VPN-туннель" to "Test über den aktiven VPN-Tunnel",
    "Сначала подключи VPN — иначе измерение будет не через туннель." to "Verbinde zuerst das VPN, damit der Test über den Tunnel läuft.",
    "Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно." to "Der Test verwendet echte HTTP-Downloads und -Uploads. Die Ergebnisse sind nicht simuliert.",
    "Удалить подписку?" to "Abonnement löschen?", "Удалить сервер?" to "Server löschen?", "УДАЛИТЬ" to "LÖSCHEN", "ОТМЕНА" to "ABBRECHEN",
    "СЕРВЕРЫ" to "SERVER", "Поиск сервера" to "Server suchen",
    "Название, страна, адрес, протокол" to "Name, Land, Adresse, Protokoll",
    "ПРОВЕРИТЬ СЕРВЕРЫ" to "SERVER PRÜFEN", "ПУСК · ВЫБРАННЫЙ СЕРВЕР" to "VERBINDEN · AUSGEWÄHLTER SERVER",
    "Выбери сервер, который прошёл проверку, чтобы запустить его вручную." to "Wähle einen erfolgreichen Server, um ihn manuell zu verbinden.",
    "Подписок пока нет." to "Noch keine Abonnements.", "ОБН." to "AKTUAL.",
    "Название группы" to "Gruppenname", "Например, Основная" to "Zum Beispiel: Haupt",
    "Ссылка на подписку" to "Abonnement-URL", "ОБНОВИТЬ" to "AKTUALISIEREN",
    "Пока нет серверов" to "Noch keine Server.",
    "Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве." to "Importiere eine Datei mit Serverlinks oder ein Base64-Abonnement. Die Server werden auf diesem Gerät gespeichert.",
    "ИМПОРТ КОНФИГУРАЦИЙ" to "KONFIGURATIONEN IMPORTIEREN",
    "По этому фильтру серверов нет. Измени поиск или выбери «Все». " to "Keine Server für diesen Filter. Ändere die Suche oder wähle Alle.",
    "ЕЩЁ НЕ ПРОВЕРЕН" to "NOCH NICHT GEPRÜFT", "ДОБАВИТЬ КОНФИГУРАЦИИ" to "KONFIGURATIONEN HINZUFÜGEN",
    "СЕРВИСЫ ПРОВЕРКИ" to "PRÜFDIENSTE",
    "Выбери сайты для проверки через VPN. Сервер считается доступным, если отвечает хотя бы один выбранный сервис." to "Wähle Websites für den VPN-Test. Ein Server gilt als erreichbar, wenn mindestens ein ausgewählter Dienst antwortet.",
    "ВЫБРАТЬ ВСЁ" to "ALLE AUSWÄHLEN", "БАЗОВЫЕ" to "GRUNDLEGEND",
    "МАГАЗИНЫ" to "SHOPS", "СОЦСЕТИ" to "SOZIALE NETZWERKE",
    "ВИДЕО / МУЗЫКА" to "VIDEO / MUSIK", "ОТКЛЮЧИТЬ ВСЁ" to "ALLE DEAKTIVIEREN",
    "ДОБАВИТЬ СВОЙ САЙТ" to "EIGENE WEBSITE HINZUFÜGEN", "Название" to "Name",
    "Например, мой сервис" to "Zum Beispiel: mein Dienst", "HTTPS-адрес" to "HTTPS-Adresse",
    "ДОБАВИТЬ СЕРВИС" to "DIENST HINZUFÜGEN",
    "Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает." to "Der Test sendet eine HTTP-GET-Anfrage über den geprüften Server. HTTP-Antworten von 2xx bis 4xx gelten als erreichbar: Eine Website kann wegen ihres Schutzes 403 liefern, obwohl die Verbindung funktioniert.",
    "МАРШРУТИЗАЦИЯ" to "ROUTING", "Какие приложения направлять через VPN." to "Welche Apps das VPN verwenden sollen.",
    "Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении." to "Wähle aus, welche Apps das VPN verwenden. Änderungen gelten ab der nächsten Verbindung.",
    "Найти приложение" to "App suchen", "АДРЕС ПРОВЕРКИ ПИНГА" to "PING-TESTADRESSE",
    "Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки." to "Diese HTTPS-Adresse wird über jeden Server geprüft und zur Latenzberechnung verwendet.",
    "СОХРАНИТЬ" to "SPEICHERN", "СБРОСИТЬ" to "ZURÜCKSETZEN", "ОФОРМЛЕНИЕ" to "DESIGN",
    "Выбери цвет интерфейса" to "Wähle die Oberflächenfarbe", "СВОЙ ЦВЕТ АКЦЕНТА" to "EIGENE AKZENTFARBE",
    "Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок." to "Gib einen HEX-Farbwert ein, um Schaltflächen, Anzeigen und Hervorhebungen anzupassen.",
    "ФОНОВОЕ ИЗОБРАЖЕНИЕ" to "HINTERGRUNDBILD", "СБРОСИТЬ ФОН" to "HINTERGRUND ZURÜCKSETZEN",
    "Готовые темы можно оставить как основу и менять цвет акцента отдельно." to "Du kannst ein Design beibehalten und die Akzentfarbe separat ändern.",
    "ЯЗЫК ПРИЛОЖЕНИЯ" to "APP-SPRACHE", "Системный язык" to "Systemsprache",
    "Главная" to "Startseite", "Серверы" to "Server", "Маршрут" to "Routing", "Спидтест" to "Geschwindigkeitstest", "Настройки" to "Einstellungen", "ПРОВЕРЕНО СЕРВЕРОВ" to "GEPRÜFTE SERVER",
    "Все" to "Alle", "Живые" to "Aktiv", "Проблемные" to "Probleme", "Не проверены" to "Nicht geprüft",
    "Сервер не выбран" to "Kein Server ausgewählt", "Активный сервер" to "Aktiver Server",
    "ПОДКЛЮЧЕНО" to "VERBUNDEN", "ПРОВЕРКА" to "PRÜFUNG", "ЗАПУСК" to "START", "НЕ ПОДКЛЮЧЕНО" to "NICHT VERBUNDEN",
    "ЗАЩИТА АКТИВНА" to "SCHUTZ AKTIV", "ПОИСК СТАБИЛЬНОГО СЕРВЕРА" to "STABILER SERVER WIRD GESUCHT",
    "УСТАНАВЛИВАЕМ ТУННЕЛЬ" to "TUNNEL WIRD GESTARTET", "НАЖМИ ДЛЯ ПОДКЛЮЧЕНИЯ" to "ZUM VERBINDEN TIPPEN",
    "ПОДПИСКИ" to "ABONNEMENTS", "Свернуть управление" to "Steuerung einklappen", "Управление источниками" to "Quellen verwalten",
    "ОТКЛЮЧЕНА · не участвует в авто-выборе" to "DEAKTIVIERT · nicht in der Autoauswahl", "Ещё не обновлялась" to "Noch nicht aktualisiert",
    "АВТООБНОВЛЕНИЕ" to "AUTOMATISCHE AKTUALISIERUNG",
    "Только при доступной сети · без постоянного фонового опроса" to "Nur bei Netzwerkverbindung · keine dauerhafte Hintergrundabfrage",
    "КАЖДЫЕ" to "ALLE", "Ч" to " Std.",
    "Поделиться подпиской" to "Abonnement teilen", "Переименовать подписку" to "Abonnement umbenennen", "ВКЛ" to "AN", "ВЫКЛ" to "AUS", "ЗАГРУЗКА…" to "LÄDT…", "ДОБАВИТЬ" to "HINZUFÜGEN",
    "Локальные конфигурации" to "Lokale Konfigurationen", "НЕДОСТУПЕН" to "NICHT VERFÜGBAR",
    "ИДЁТ ТЕСТ…" to "TEST LÄUFT…", "ЗАПУСТИТЬ SPEED TEST" to "SPEEDTEST STARTEN",
    "Все приложения через VPN" to "Alle Apps über VPN", "Только выбранные через VPN" to "Nur ausgewählte Apps über VPN",
    "Все через VPN, кроме выбранных" to "Alle Apps außer ausgewählten über VPN", "Сначала выбери хотя бы одно приложение ниже." to "Wähle zuerst mindestens eine App unten aus.",
    "СКРЫТЬ СПИСОК ПРИЛОЖЕНИЙ" to "APP-LISTE AUSBLENDEN", "ВЫБРАНО" to "AUSGEWÄHLT", "ПРИМЕНИТЬ" to "ANWENDEN",
    "ОБНОВЛЕНИЕ ONPULSE" to "ONPULSE-UPDATE",
    "Проверка новых версий и установка без удаления приложения и потери настроек." to "Suche nach neuen Versionen und installiere sie ohne App-Löschung oder Verlust der Einstellungen.",
    "Проверяю обновления…" to "Suche nach Updates…",
    "Установлена последняя версия." to "Die neueste Version ist installiert.",
    "Доступна версия" to "Version verfügbar",
    "Загружаю APK…" to "APK wird heruntergeladen…",
    "СКАЧАТЬ ОБНОВЛЕНИЕ" to "UPDATE HERUNTERLADEN",
    "Версия" to "Version",
    "загружена и проверена." to "heruntergeladen und geprüft.",
    "УСТАНОВИТЬ ОБНОВЛЕНИЕ" to "UPDATE INSTALLIEREN",
    "Android попросит подтвердить установку. Настройки и подписки сохраняются." to "Android bittet dich, die Installation zu bestätigen. Einstellungen und Abonnements bleiben erhalten.",
    "ПРОВЕРИТЬ ЕЩЁ РАЗ" to "ERNEUT PRÜFEN"
)

private val turkish = mapOf(
    "Пользовательский фон" to "Özel arka plan",
    "Разрешить работу в фоне?" to "Arka planda çalışmaya izin verilsin mi?",
    "Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора." to "Android, ekran kilitliyken veya uygulama arka plandayken OnPulse'u kısıtlayabilir. VPN bağlantısının sürmesi için pil kullanımını kısıtlamamayı öneriyoruz. Pil tüketimi biraz artabilir.",
    "НАСТРОИТЬ" to "AYARLA", "ПОЗЖЕ" to "SONRA",
    "СЕРВЕР ВЫХОДА" to "ÇIKIŞ SUNUCUSU", "АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА" to "EN İYİ SUNUCUYU OTOMATİK SEÇ",
    "ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ" to "GÜVENLİ TÜNEL AKTİF",
    "СОХРАНИТЬ ЛОГИ В TXT" to "GÜNLÜKLERİ TXT OLARAK KAYDET",
    "СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ" to "TANI GÜNLÜKLERİNİ KOPYALA",
    "Измерение через активный VPN-туннель" to "Etkin VPN tüneli üzerinden test",
    "Сначала подключи VPN — иначе измерение будет не через туннель." to "Testin tünel üzerinden yapılması için önce VPN'e bağlan.",
    "Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно." to "Test gerçek HTTP indirme ve yükleme işlemleri kullanır. Sonuçlar simüle edilmez.",
    "Удалить подписку?" to "Abonelik silinsin mi?", "Удалить сервер?" to "Sunucu silinsin mi?", "УДАЛИТЬ" to "SİL", "ОТМЕНА" to "İPTAL",
    "СЕРВЕРЫ" to "SUNUCULAR", "Поиск сервера" to "Sunucu ara",
    "Название, страна, адрес, протокол" to "Ad, ülke, adres, protokol",
    "ПРОВЕРИТЬ СЕРВЕРЫ" to "SUNUCULARI KONTROL ET", "ПУСК · ВЫБРАННЫЙ СЕРВЕР" to "BAĞLAN · SEÇİLİ SUNUCU",
    "Выбери сервер, который прошёл проверку, чтобы запустить его вручную." to "Elle bağlanmak için kontrolü geçen bir sunucu seç.",
    "Подписок пока нет." to "Henüz abonelik yok.", "ОБН." to "YENİLE",
    "Название группы" to "Grup adı", "Например, Основная" to "Örneğin, Ana",
    "Ссылка на подписку" to "Abonelik bağlantısı", "ОБНОВИТЬ" to "GÜNCELLE",
    "Пока нет серверов" to "Henüz sunucu yok.",
    "Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве." to "Sunucu bağlantıları veya Base64 aboneliği içeren bir dosya içe aktar. Sunucular cihazda saklanır.",
    "ИМПОРТ КОНФИГУРАЦИЙ" to "YAPILANDIRMALARI İÇE AKTAR",
    "По этому фильтру серверов нет. Измени поиск или выбери «Все». " to "Bu filtrede sunucu yok. Aramayı değiştir veya Tümü'nü seç.",
    "ЕЩЁ НЕ ПРОВЕРЕН" to "HENÜZ KONTROL EDİLMEDİ", "ДОБАВИТЬ КОНФИГУРАЦИИ" to "YAPILANDIRMA EKLE",
    "СЕРВИСЫ ПРОВЕРКИ" to "KONTROL HİZMETLERİ",
    "Выбери сайты для проверки через VPN. Сервер считается доступным, если отвечает хотя бы один выбранный сервис." to "VPN üzerinden test edilecek siteleri seç. En az bir seçili hizmet yanıt verirse sunucu erişilebilir sayılır.",
    "ВЫБРАТЬ ВСЁ" to "TÜMÜNÜ SEÇ", "БАЗОВЫЕ" to "TEMEL",
    "МАГАЗИНЫ" to "ALIŞVERİŞ", "СОЦСЕТИ" to "SOSYAL",
    "ВИДЕО / МУЗЫКА" to "VİDEO / MÜZİK", "ОТКЛЮЧИТЬ ВСЁ" to "TÜMÜNÜ KAPAT",
    "ДОБАВИТЬ СВОЙ САЙТ" to "ÖZEL SİTE EKLE", "Название" to "Ad",
    "Например, мой сервис" to "Örneğin, hizmetim", "HTTPS-адрес" to "HTTPS adresi",
    "ДОБАВИТЬ СЕРВИС" to "HİZMET EKLE",
    "Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает." to "Kontrol, test edilen sunucu üzerinden HTTP GET isteği gönderir. 2xx–4xx yanıtları erişilebilir sayılır; site koruması bağlantı çalışsa bile 403 döndürebilir.",
    "МАРШРУТИЗАЦИЯ" to "YÖNLENDİRME", "Какие приложения направлять через VPN." to "VPN'i hangi uygulamaların kullanacağını seç.",
    "Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении." to "VPN'i kullanacak uygulamaları seç. Değişiklikler sonraki bağlantıda uygulanır.",
    "Найти приложение" to "Uygulama bul", "АДРЕС ПРОВЕРКИ ПИНГА" to "PING KONTROL ADRESİ",
    "Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки." to "Bu HTTPS adresi her sunucu üzerinden kontrol edilir ve gecikme hesabında kullanılır.",
    "СОХРАНИТЬ" to "KAYDET", "СБРОСИТЬ" to "SIFIRLA", "ОФОРМЛЕНИЕ" to "GÖRÜNÜM",
    "Выбери цвет интерфейса" to "Arayüz rengini seç", "СВОЙ ЦВЕТ АКЦЕНТА" to "ÖZEL VURGU RENGİ",
    "Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок." to "Düğmeleri, göstergeleri ve vurguları değiştirmek için bir HEX rengi gir.",
    "ФОНОВОЕ ИЗОБРАЖЕНИЕ" to "ARKA PLAN GÖRSELİ", "СБРОСИТЬ ФОН" to "ARKA PLANI SIFIRLA",
    "Готовые темы можно оставить как основу и менять цвет акцента отдельно." to "Hazır temayı koruyup vurgu rengini ayrıca değiştirebilirsin.",
    "ЯЗЫК ПРИЛОЖЕНИЯ" to "UYGULAMA DİLİ", "Системный язык" to "Sistem dili",
    "Главная" to "Ana sayfa", "Серверы" to "Sunucular", "Маршрут" to "Yönlendirme", "Спидтест" to "Hız testi", "Настройки" to "Ayarlar", "ПРОВЕРЕНО СЕРВЕРОВ" to "KONTROL EDİLEN SUNUCULAR",
    "Все" to "Tümü", "Живые" to "Çalışan", "Проблемные" to "Sorunlu", "Не проверены" to "Kontrol edilmedi",
    "Сервер не выбран" to "Sunucu seçilmedi", "Активный сервер" to "Etkin sunucu",
    "ПОДКЛЮЧЕНО" to "BAĞLANDI", "ПРОВЕРКА" to "KONTROL", "ЗАПУСК" to "BAŞLATILIYOR", "НЕ ПОДКЛЮЧЕНО" to "BAĞLI DEĞİL",
    "ЗАЩИТА АКТИВНА" to "KORUMA ETKİN", "ПОИСК СТАБИЛЬНОГО СЕРВЕРА" to "KARARLI SUNUCU ARANIYOR",
    "УСТАНАВЛИВАЕМ ТУННЕЛЬ" to "TÜNEL BAŞLATILIYOR", "НАЖМИ ДЛЯ ПОДКЛЮЧЕНИЯ" to "BAĞLANMAK İÇİN DOKUN",
    "ПОДПИСКИ" to "ABONELİKLER", "Свернуть управление" to "Kontrolleri daralt", "Управление источниками" to "Kaynakları yönet",
    "ОТКЛЮЧЕНА · не участвует в авто-выборе" to "DEVRE DIŞI · otomatik seçimde yok", "Ещё не обновлялась" to "Henüz güncellenmedi",
    "АВТООБНОВЛЕНИЕ" to "OTOMATİK YENİLEME",
    "Только при доступной сети · без постоянного фонового опроса" to "Yalnızca ağ bağlantısında · sürekli arka plan sorgusu yok",
    "КАЖДЫЕ" to "HER", "Ч" to " SA",
    "Поделиться подпиской" to "Aboneliği paylaş", "Переименовать подписку" to "Aboneliği yeniden adlandır", "ВКЛ" to "AÇIK", "ВЫКЛ" to "KAPALI", "ЗАГРУЗКА…" to "YÜKLENİYOR…", "ДОБАВИТЬ" to "EKLE",
    "Локальные конфигурации" to "Yerel yapılandırmalar", "НЕДОСТУПЕН" to "KULLANILAMIYOR",
    "ИДЁТ ТЕСТ…" to "TEST EDİLİYOR…", "ЗАПУСТИТЬ SPEED TEST" to "HIZ TESTİNİ BAŞLAT",
    "Все приложения через VPN" to "Tüm uygulamalar VPN üzerinden", "Только выбранные через VPN" to "Yalnızca seçilen uygulamalar VPN üzerinden",
    "Все через VPN, кроме выбранных" to "Seçilenler hariç tüm uygulamalar VPN üzerinden", "Сначала выбери хотя бы одно приложение ниже." to "Önce aşağıdan en az bir uygulama seç.",
    "СКРЫТЬ СПИСОК ПРИЛОЖЕНИЙ" to "UYGULAMA LİSTESİNİ GİZLE", "ВЫБРАНО" to "SEÇİLDİ", "ПРИМЕНИТЬ" to "UYGULA",
    "ОБНОВЛЕНИЕ ONPULSE" to "ONPULSE GÜNCELLEMESİ",
    "Проверка новых версий и установка без удаления приложения и потери настроек." to "Yeni sürümleri kontrol et ve uygulamayı silmeden, ayarları kaybetmeden yükle.",
    "Проверяю обновления…" to "Güncellemeler kontrol ediliyor…",
    "Установлена последняя версия." to "En son sürüm yüklü.",
    "Доступна версия" to "Kullanılabilir sürüm",
    "Загружаю APK…" to "APK indiriliyor…",
    "СКАЧАТЬ ОБНОВЛЕНИЕ" to "GÜNCELLEMEYİ İNDİR",
    "Версия" to "Sürüm",
    "загружена и проверена." to "indirildi ve doğrulandı.",
    "УСТАНОВИТЬ ОБНОВЛЕНИЕ" to "GÜNCELLEMEYİ YÜKLE",
    "Android попросит подтвердить установку. Настройки и подписки сохраняются." to "Android kurulumu onaylamanı isteyecek. Ayarların ve aboneliklerin korunur.",
    "ПРОВЕРИТЬ ЕЩЁ РАЗ" to "TEKRAR KONTROL ET"
)

@Composable
fun localizedText(source: String): String {
    val language = LocalAppLanguage.current
    return when (language) {
        "en" -> english[source] ?: source
        "de" -> german[source] ?: source
        "tr" -> turkish[source] ?: source
        else -> source
    }
}

@Composable
fun localizedRuntimeRoute(mode: String, count: Int): String = when (LocalAppLanguage.current) {
    "en" -> when (mode) {
        "selected" -> "Route: only $count selected apps"
        "excluded" -> "Route: all apps except $count excluded"
        else -> "Route: all apps through VPN"
    }
    "de" -> when (mode) {
        "selected" -> "Route: nur $count ausgewählte Apps"
        "excluded" -> "Route: alle Apps außer $count ausgeschlossenen"
        else -> "Route: alle Apps über VPN"
    }
    "tr" -> when (mode) {
        "selected" -> "Yönlendirme: yalnızca seçilen $count uygulama"
        "excluded" -> "Yönlendirme: hariç tutulan $count uygulama dışında tümü"
        else -> "Yönlendirme: tüm uygulamalar VPN üzerinden"
    }
    else -> when (mode) {
        "selected" -> "Маршрут: только $count выбранных приложений"
        "excluded" -> "Маршрут: все приложения, кроме $count исключённых"
        else -> "Маршрут: все приложения через VPN"
    }
}

@Composable
fun localizedRuntimeServerCount(saved: Int, live: Int): String = when (LocalAppLanguage.current) {
    "en" -> "SAVED: $saved · LIVE: $live"
    "de" -> "GESPEICHERT: $saved · AKTIV: $live"
    "tr" -> "KAYITLI: $saved · ETKİN: $live"
    else -> "СОХРАНЕНО: $saved · ЖИВЫХ: $live"
}

@Composable
fun localizedRuntimeMessage(source: String): String {
    val language = LocalAppLanguage.current
    if (language == "ru") return source
    val translations = when (language) {
        "en" -> mapOf(
            "Подготовка теста…" to "Preparing test…",
            "Тест завершён" to "Test completed",
            "VPN-движок ещё не подключён" to "VPN engine is not connected yet",
            "Тест скорости доступен после подключения" to "Speed test is available after connecting",
            "Сначала импортируй серверы на вкладке Серверы" to "Import servers on the Servers tab first",
            "Сначала выбери сервер" to "Select a server first",
            "Этот сервер ещё не прошёл проверку. Сначала нажми «Проверить серверы»." to "This server has not been checked yet. Tap Check servers first.",
            "Дождись завершения проверки серверов" to "Wait for the server check to finish",
            "Нет импортированных серверов" to "No imported servers",
                        "Не удалось проверить обновления" to "Could not check for updates",
            "Не удалось загрузить обновление" to "Could not download the update",
            "Не удалось открыть установщик" to "Could not open the installer",
            "Некорректная версия в манифесте" to "Invalid version in update manifest",
            "APK должен загружаться из официального канала OnPulse" to "The APK must be downloaded from the official OnPulse channel",
            "В манифесте отсутствует корректная SHA-256 сумма APK" to "The manifest does not contain a valid APK SHA-256 checksum",
            "Контрольная сумма APK не совпала. Установка отменена." to "APK checksum mismatch. Installation cancelled.",
            "Файл не является Android-приложением" to "The file is not an Android application",
            "APK принадлежит другому приложению" to "This APK belongs to another app",
            "Версия APK не совпадает с манифестом" to "APK version does not match the manifest",
            "Не удалось сохранить загруженный APK" to "Could not save the downloaded APK",
            "Не удалось скачать APK" to "Could not download the APK",
            "APK превышает допустимый размер" to "APK exceeds the allowed size",
            "Некорректный размер APK" to "Invalid APK size",
            "Проверка не вернула результатов" to "The check returned no results"
        )
        "de" -> mapOf(
            "Подготовка теста…" to "Test wird vorbereitet…",
            "Тест завершён" to "Test abgeschlossen",
            "VPN-движок ещё не подключён" to "VPN-Engine ist noch nicht verbunden",
            "Тест скорости доступен после подключения" to "Der Geschwindigkeitstest ist nach dem Verbinden verfügbar",
            "Сначала импортируй серверы на вкладке Серверы" to "Importiere zuerst Server auf der Registerkarte Server",
            "Сначала выбери сервер" to "Wähle zuerst einen Server",
            "Этот сервер ещё не прошёл проверку. Сначала нажми «Проверить серверы»." to "Dieser Server wurde noch nicht geprüft. Tippe zuerst auf Server prüfen.",
            "Дождись завершения проверки серверов" to "Warte, bis die Serverprüfung abgeschlossen ist",
            "Нет импортированных серверов" to "Keine Server importiert",
                        "Не удалось проверить обновления" to "Updates konnten nicht geprüft werden",
            "Не удалось загрузить обновление" to "Update konnte nicht heruntergeladen werden",
            "Не удалось открыть установщик" to "Installationsprogramm konnte nicht geöffnet werden",
            "Некорректная версия в манифесте" to "Ungültige Version im Update-Manifest",
            "APK должен загружаться из официального канала OnPulse" to "Die APK muss aus dem offiziellen OnPulse-Kanal geladen werden",
            "В манифесте отсутствует корректная SHA-256 сумма APK" to "Im Manifest fehlt eine gültige SHA-256-Prüfsumme der APK",
            "Контрольная сумма APK не совпала. Установка отменена." to "APK-Prüfsumme stimmt nicht überein. Installation abgebrochen.",
            "Файл не является Android-приложением" to "Die Datei ist keine Android-App",
            "APK принадлежит другому приложению" to "Diese APK gehört zu einer anderen App",
            "Версия APK не совпадает с манифестом" to "Die APK-Version stimmt nicht mit dem Manifest überein",
            "Не удалось сохранить загруженный APK" to "Die heruntergeladene APK konnte nicht gespeichert werden",
            "Не удалось скачать APK" to "APK konnte nicht heruntergeladen werden",
            "APK превышает допустимый размер" to "APK überschreitet die zulässige Größe",
            "Некорректный размер APK" to "Ungültige APK-Größe",
            "Проверка не вернула результатов" to "Die Prüfung hat keine Ergebnisse geliefert"
        )
        else -> mapOf(
            "Подготовка теста…" to "Test hazırlanıyor…",
            "Тест завершён" to "Test tamamlandı",
            "VPN-движок ещё не подключён" to "VPN motoru henüz bağlı değil",
            "Тест скорости доступен после подключения" to "Hız testi bağlantıdan sonra kullanılabilir",
            "Сначала импортируй серверы на вкладке Серверы" to "Önce Sunucular sekmesinden sunucu içe aktar",
            "Сначала выбери сервер" to "Önce bir sunucu seç",
            "Этот сервер ещё не прошёл проверку. Сначала нажми «Проверить серверы»." to "Bu sunucu henüz kontrol edilmedi. Önce Sunucuları kontrol et'e dokun.",
            "Дождись завершения проверки серверов" to "Sunucu kontrolünün bitmesini bekle",
            "Нет импортированных серверов" to "İçe aktarılmış sunucu yok",
                        "Не удалось проверить обновления" to "Güncellemeler kontrol edilemedi",
            "Не удалось загрузить обновление" to "Güncelleme indirilemedi",
            "Не удалось открыть установщик" to "Yükleyici açılamadı",
            "Некорректная версия в манифесте" to "Güncelleme bildiriminde geçersiz sürüm",
            "APK должен загружаться из официального канала OnPulse" to "APK, resmi OnPulse kanalından indirilmelidir",
            "В манифесте отсутствует корректная SHA-256 сумма APK" to "Bildirimde geçerli APK SHA-256 özeti yok",
            "Контрольная сумма APK не совпала. Установка отменена." to "APK özeti eşleşmedi. Kurulum iptal edildi.",
            "Файл не является Android-приложением" to "Dosya bir Android uygulaması değil",
            "APK принадлежит другому приложению" to "Bu APK başka bir uygulamaya ait",
            "Версия APK не совпадает с манифестом" to "APK sürümü bildirimle eşleşmiyor",
            "Не удалось сохранить загруженный APK" to "İndirilen APK kaydedilemedi",
            "Не удалось скачать APK" to "APK indirilemedi",
            "APK превышает допустимый размер" to "APK izin verilen boyutu aşıyor",
            "Некорректный размер APK" to "Geçersiz APK boyutu",
            "Проверка не вернула результатов" to "Kontrol sonuç döndürmedi"
        )
    }
    val runtimeTranslations = when (language) {
        "en" -> mapOf(
            "VPN-движок готов к запуску" to "VPN engine is ready to start",
            "libXray вернул пустой ответ" to "libXray returned an empty response",
            "Некорректный TUN descriptor" to "Invalid TUN descriptor",
            "libXray не вернул список outbounds" to "libXray did not return the outbound list",
            "В конфигурации нет рабочих outbound" to "No usable outbound in the configuration",
            "libXray не вернул основной outbound" to "libXray did not return the primary outbound",
            "Нет серверов для проверки" to "No servers to check",
            "Слишком много серверов для одной проверки" to "Too many servers for a single check",
            "libXray не вернул рабочий outbound" to "libXray did not return a usable outbound",
            "Xray не подтвердил запуск (getXrayState=false)" to "Xray did not confirm startup (getXrayState=false)",
            "Xray не подтвердил остановку за 5 секунд; новый туннель не запускался" to "Xray did not confirm shutdown within 5 seconds; a new tunnel was not started",
            "Не выбрана конфигурация" to "No configuration selected",
            "Запуск VPN…" to "Starting VPN…",
            "Предыдущий процесс Xray ещё работает; новый туннель не запускался" to "The previous Xray process is still running; a new tunnel was not started",
            "Подготовка защищённого туннеля…" to "Preparing secure tunnel…",
            "Android не создал VPN-интерфейс" to "Android did not create the VPN interface",
            "Конфигурация TUN собрана" to "TUN configuration assembled",
            "Конфигурация прошла testXray" to "Configuration passed testXray",
            "Вызов runXray" to "Calling runXray",
            "Xray остановился сразу после запуска" to "Xray stopped immediately after startup",
            "Сервис отметил подключение" to "Service marked as connected",
            "Защищённое соединение активно" to "Secure connection is active",
            "OnPulse подключён" to "OnPulse connected",
            "Защищённое соединение восстановлено" to "Secure connection restored",
            "VPN запущен, но Xray не отвечает" to "VPN started, but Xray is not responding",
            "Проблема с VPN-соединением" to "VPN connection problem",
            "VPN отключён" to "VPN disconnected",
            "Отключи VPN перед удалением сервера." to "Disconnect the VPN before deleting a server",
            "Сервер удалён." to "Server removed",
            "Проверяю задержку…" to "Checking latency…",
            "Измеряю загрузку…" to "Measuring download…",
            "Измеряю отдачу…" to "Measuring upload…",
            "Сервер теста не ответил" to "The test server did not respond",
            "Не удалось загрузить тестовый файл" to "Could not download the test file",
            "Сервер не принял тест загрузки" to "The server did not accept the upload test",
            "Недостаточно данных для измерения скорости" to "Not enough data to measure speed"
        )
        "de" -> mapOf(
            "VPN-движок готов к запуску" to "VPN-Engine ist startbereit",
            "libXray вернул пустой ответ" to "libXray hat eine leere Antwort zurückgegeben",
            "Некорректный TUN descriptor" to "Ungültiger TUN-Deskriptor",
            "libXray не вернул список outbounds" to "libXray hat keine Outbound-Liste zurückgegeben",
            "В конфигурации нет рабочих outbound" to "Keine nutzbaren Outbounds in der Konfiguration",
            "libXray не вернул основной outbound" to "libXray hat keinen primären Outbound zurückgegeben",
            "Нет серверов для проверки" to "Keine Server zum Prüfen",
            "Слишком много серверов для одной проверки" to "Zu viele Server für eine Prüfung",
            "libXray не вернул рабочий outbound" to "libXray hat keinen nutzbaren Outbound zurückgegeben",
            "Xray не подтвердил запуск (getXrayState=false)" to "Xray hat den Start nicht bestätigt (getXrayState=false)",
            "Xray не подтвердил остановку за 5 секунд; новый туннель не запускался" to "Xray hat das Beenden innerhalb von 5 Sekunden nicht bestätigt; kein neuer Tunnel gestartet",
            "Не выбрана конфигурация" to "Keine Konfiguration ausgewählt",
            "Запуск VPN…" to "VPN wird gestartet…",
            "Предыдущий процесс Xray ещё работает; новый туннель не запускался" to "Der vorherige Xray-Prozess läuft noch; kein neuer Tunnel gestartet",
            "Подготовка защищённого туннеля…" to "Sicherer Tunnel wird vorbereitet…",
            "Android не создал VPN-интерфейс" to "Android hat die VPN-Schnittstelle nicht erstellt",
            "Конфигурация TUN собрана" to "TUN-Konfiguration erstellt",
            "Конфигурация прошла testXray" to "Konfiguration hat testXray bestanden",
            "Вызов runXray" to "runXray wird aufgerufen",
            "Xray остановился сразу после запуска" to "Xray wurde direkt nach dem Start beendet",
            "Сервис отметил подключение" to "Dienst hat die Verbindung markiert",
            "Защищённое соединение активно" to "Sichere Verbindung ist aktiv",
            "OnPulse подключён" to "OnPulse verbunden",
            "Защищённое соединение восстановлено" to "Sichere Verbindung wiederhergestellt",
            "VPN запущен, но Xray не отвечает" to "VPN gestartet, aber Xray antwortet nicht",
            "Проблема с VPN-соединением" to "Problem mit der VPN-Verbindung",
            "VPN отключён" to "VPN getrennt",
            "Отключи VPN перед удалением сервера." to "Trenne das VPN, bevor du einen Server löschst",
            "Сервер удалён." to "Server entfernt",
            "Проверяю задержку…" to "Latenz wird geprüft…",
            "Измеряю загрузку…" to "Download wird gemessen…",
            "Измеряю отдачу…" to "Upload wird gemessen…",
            "Сервер теста не ответил" to "Der Testserver hat nicht geantwortet",
            "Не удалось загрузить тестовый файл" to "Testdatei konnte nicht heruntergeladen werden",
            "Сервер не принял тест загрузки" to "Der Server hat den Upload-Test nicht angenommen",
            "Недостаточно данных для измерения скорости" to "Nicht genügend Daten für die Geschwindigkeitsmessung"
        )
        else -> mapOf(
            "VPN-движок готов к запуску" to "VPN motoru başlatılmaya hazır",
            "libXray вернул пустой ответ" to "libXray boş yanıt döndürdü",
            "Некорректный TUN descriptor" to "Geçersiz TUN tanımlayıcısı",
            "libXray не вернул список outbounds" to "libXray outbound listesini döndürmedi",
            "В конфигурации нет рабочих outbound" to "Yapılandırmada kullanılabilir outbound yok",
            "libXray не вернул основной outbound" to "libXray ana outbound'u döndürmedi",
            "Нет серверов для проверки" to "Kontrol edilecek sunucu yok",
            "Слишком много серверов для одной проверки" to "Tek bir kontrol için çok fazla sunucu var",
            "libXray не вернул рабочий outbound" to "libXray kullanılabilir outbound döndürmedi",
            "Xray не подтвердил запуск (getXrayState=false)" to "Xray başlatmayı doğrulamadı (getXrayState=false)",
            "Xray не подтвердил остановку за 5 секунд; новый туннель не запускался" to "Xray 5 saniye içinde durduğunu doğrulamadı; yeni tünel başlatılmadı",
            "Не выбрана конфигурация" to "Yapılandırma seçilmedi",
            "Запуск VPN…" to "VPN başlatılıyor…",
            "Предыдущий процесс Xray ещё работает; новый туннель не запускался" to "Önceki Xray işlemi hâlâ çalışıyor; yeni tünel başlatılmadı",
            "Подготовка защищённого туннеля…" to "Güvenli tünel hazırlanıyor…",
            "Android не создал VPN-интерфейс" to "Android VPN arayüzünü oluşturmadı",
            "Конфигурация TUN собрана" to "TUN yapılandırması hazırlandı",
            "Конфигурация прошла testXray" to "Yapılandırma testXray kontrolünü geçti",
            "Вызов runXray" to "runXray çağrılıyor",
            "Xray остановился сразу после запуска" to "Xray başlatıldıktan hemen sonra durdu",
            "Сервис отметил подключение" to "Hizmet bağlantıyı etkin olarak işaretledi",
            "Защищённое соединение активно" to "Güvenli bağlantı etkin",
            "OnPulse подключён" to "OnPulse bağlandı",
            "Защищённое соединение восстановлено" to "Güvenli bağlantı yeniden kuruldu",
            "VPN запущен, но Xray не отвечает" to "VPN başlatıldı ancak Xray yanıt vermiyor",
            "Проблема с VPN-соединением" to "VPN bağlantı sorunu",
            "VPN отключён" to "VPN bağlantısı kesildi",
            "Отключи VPN перед удалением сервера." to "Sunucuyu silmeden önce VPN bağlantısını kes",
            "Сервер удалён." to "Sunucu silindi",
            "Проверяю задержку…" to "Gecikme kontrol ediliyor…",
            "Измеряю загрузку…" to "İndirme hızı ölçülüyor…",
            "Измеряю отдачу…" to "Yükleme hızı ölçülüyor…",
            "Сервер теста не ответил" to "Test sunucusu yanıt vermedi",
            "Не удалось загрузить тестовый файл" to "Test dosyası indirilemedi",
            "Сервер не принял тест загрузки" to "Sunucu yükleme testini kabul etmedi",
            "Недостаточно данных для измерения скорости" to "Hız ölçümü için yeterli veri yok"
        )
    }
    runtimeTranslations[source]?.let { return it }
    val commonStatus = when (language) {
        "en" -> mapOf(
            "Разрешение VPN не выдано" to "VPN permission was not granted",
            "Логи скопированы. Теперь просто вставь их сюда в чат." to "Logs copied. Paste them here in the chat.",
            "Дождись завершения проверки серверов" to "Wait for the server check to finish",
            "Нет импортированных серверов" to "No imported servers",
            "Проверка не вернула результатов" to "The check returned no results",
            "Выбери хотя бы один сервис в разделе «Ещё → Сервисы проверки»" to "Choose at least one service in More → Check services",
            "Сначала отключи VPN — проверка серверов временно использует отдельный Xray-процесс." to "Disconnect the VPN first — server checks temporarily use a separate Xray process.",
            "Xray ещё запускается или не подтвердил остановку. Проверка заблокирована, чтобы не пометить все серверы мёртвыми." to "Xray is still starting or has not confirmed shutdown. The check is blocked to avoid marking all servers as dead.",
            "Проверка серверов: 0/" to "Server check: 0/",
            "Проверка завершена. Живых серверов: " to "Check complete. Live servers: ",
            "Сервер: " to "Server: ",
            "Не удалось прочитать файл" to "Could not read the file",
            "Не нашёл поддерживаемых ссылок. Нужны VLESS, VMess, Trojan, Shadowsocks или Base64-подписка." to "No supported links found. VLESS, VMess, Trojan, Shadowsocks or Base64 subscriptions are supported.",
            "Логи скопированы. Теперь просто вставь их сюда в чат." to "Logs copied. Paste them here in the chat.",
            "Подписка превышает лимит 5 МБ" to "Subscription exceeds the 5 MB limit",
            "Укажи ссылку подписки с https:// или http://" to "Enter a subscription URL starting with https:// or http://",
            "Подписка загружена, но поддерживаемых конфигураций не найдено." to "Subscription downloaded, but no supported configurations were found.",
            "Подписка включена." to "Subscription enabled.",
            "Отключи VPN перед удалением подписки." to "Disconnect the VPN before deleting a subscription.",
            "Подписка удалена вместе с её серверами." to "Subscription and its servers deleted.",
            "Такой сервис уже добавлен." to "This service has already been added.",
            "Нужна корректная HTTPS-ссылка." to "A valid HTTPS URL is required.",
            "Можно добавить не более 30 собственных сервисов." to "You can add up to 30 custom services.",
            "Укажи название до 32 символов." to "Enter a name of up to 32 characters."
        )
        "de" -> mapOf(
            "Разрешение VPN не выдано" to "VPN-Berechtigung wurde nicht erteilt",
            "Логи скопированы. Теперь просто вставь их сюда в чат." to "Protokolle kopiert. Füge sie hier im Chat ein.",
            "Дождись завершения проверки серверов" to "Warte, bis die Serverprüfung abgeschlossen ist",
            "Нет импортированных серверов" to "Keine Server importiert",
            "Проверка не вернула результатов" to "Die Prüfung hat keine Ergebnisse geliefert",
            "Выбери хотя бы один сервис в разделе «Ещё → Сервисы проверки»" to "Wähle mindestens einen Dienst unter Mehr → Prüfdienste aus",
            "Сначала отключи VPN — проверка серверов временно использует отдельный Xray-процесс." to "Trenne zuerst das VPN — die Serverprüfung verwendet vorübergehend einen separaten Xray-Prozess.",
            "Xray ещё запускается или не подтвердил остановку. Проверка заблокирована, чтобы не пометить все серверы мёртвыми." to "Xray startet noch oder hat das Beenden nicht bestätigt. Die Prüfung ist gesperrt, damit nicht alle Server als ausgefallen markiert werden.",
            "Проверка серверов: 0/" to "Serverprüfung: 0/",
            "Проверка завершена. Живых серверов: " to "Prüfung abgeschlossen. Aktive Server: ",
            "Сервер: " to "Server: ",
            "Не удалось прочитать файл" to "Datei konnte nicht gelesen werden",
            "Не нашёл поддерживаемых ссылок. Нужны VLESS, VMess, Trojan, Shadowsocks или Base64-подписка." to "Keine unterstützten Links gefunden. Unterstützt werden VLESS, VMess, Trojan, Shadowsocks oder Base64-Abonnements.",
            "Логи скопированы. Теперь просто вставь их сюда в чат." to "Protokolle kopiert. Füge sie hier im Chat ein.",
            "Подписка превышает лимит 5 МБ" to "Abonnement überschreitet das Limit von 5 MB",
            "Укажи ссылку подписки с https:// или http://" to "Gib eine Abonnement-URL mit https:// oder http:// ein",
            "Подписка загружена, но поддерживаемых конфигураций не найдено." to "Abonnement geladen, aber keine unterstützten Konfigurationen gefunden.",
            "Подписка включена." to "Abonnement aktiviert.",
            "Отключи VPN перед удалением подписки." to "Trenne das VPN, bevor du ein Abonnement löschst.",
            "Подписка удалена вместе с её серверами." to "Abonnement und zugehörige Server gelöscht.",
            "Такой сервис уже добавлен." to "Dieser Dienst wurde bereits hinzugefügt.",
            "Нужна корректная HTTPS-ссылка." to "Eine gültige HTTPS-URL ist erforderlich.",
            "Можно добавить не более 30 собственных сервисов." to "Du kannst bis zu 30 eigene Dienste hinzufügen.",
            "Укажи название до 32 символов." to "Gib einen Namen mit höchstens 32 Zeichen ein."
        )
        else -> mapOf(
            "Разрешение VPN не выдано" to "VPN izni verilmedi",
            "Логи скопированы. Теперь просто вставь их сюда в чат." to "Günlükler kopyalandı. Buraya sohbete yapıştır.",
            "Дождись завершения проверки серверов" to "Sunucu kontrolünün bitmesini bekle",
            "Нет импортированных серверов" to "İçe aktarılmış sunucu yok",
            "Проверка не вернула результатов" to "Kontrol sonuç döndürmedi",
            "Выбери хотя бы один сервис в разделе «Ещё → Сервисы проверки»" to "Daha Fazla → Kontrol Hizmetleri bölümünden en az bir hizmet seç",
            "Сначала отключи VPN — проверка серверов временно использует отдельный Xray-процесс." to "Önce VPN bağlantısını kes — sunucu kontrolü geçici olarak ayrı bir Xray işlemi kullanır.",
            "Xray ещё запускается или не подтвердил остановку. Проверка заблокирована, чтобы не пометить все серверы мёртвыми." to "Xray hâlâ başlatılıyor veya durduğunu doğrulamadı. Tüm sunucuların bozuk işaretlenmesini önlemek için kontrol engellendi.",
            "Проверка серверов: 0/" to "Sunucu kontrolü: 0/",
            "Проверка завершена. Живых серверов: " to "Kontrol tamamlandı. Çalışan sunucular: ",
            "Сервер: " to "Sunucu: ",
            "Не удалось прочитать файл" to "Dosya okunamadı",
            "Не нашёл поддерживаемых ссылок. Нужны VLESS, VMess, Trojan, Shadowsocks или Base64-подписка." to "Desteklenen bağlantı bulunamadı. VLESS, VMess, Trojan, Shadowsocks veya Base64 abonelikleri desteklenir.",
            "Логи скопированы. Теперь просто вставь их сюда в чат." to "Günlükler kopyalandı. Buraya sohbete yapıştır.",
            "Подписка превышает лимит 5 МБ" to "Abonelik 5 MB sınırını aşıyor",
            "Укажи ссылку подписки с https:// или http://" to "https:// veya http:// ile başlayan bir abonelik bağlantısı gir",
            "Подписка загружена, но поддерживаемых конфигураций не найдено." to "Abonelik indirildi ancak desteklenen yapılandırma bulunamadı.",
            "Подписка включена." to "Abonelik etkinleştirildi.",
            "Отключи VPN перед удалением подписки." to "Aboneliği silmeden önce VPN bağlantısını kes.",
            "Подписка удалена вместе с её серверами." to "Abonelik ve sunucuları silindi.",
            "Такой сервис уже добавлен." to "Bu hizmet zaten eklendi.",
            "Нужна корректная HTTPS-ссылка." to "Geçerli bir HTTPS bağlantısı gerekli.",
            "Можно добавить не более 30 собственных сервисов." to "En fazla 30 özel hizmet ekleyebilirsin.",
            "Укажи название до 32 символов." to "32 karakteri aşmayan bir ad gir."
        )
    }
    commonStatus[source]?.let { return it }
    if (source.startsWith("Добавлено серверов: ")) {
        val prefix = when (language) { "en" -> "Servers added: "; "de" -> "Server hinzugefügt: "; else -> "Eklenen sunucu: " }
        return source.replace("Добавлено серверов: ", prefix).replace("Всего:", when (language) { "en" -> "Total:"; "de" -> "Gesamt:"; else -> "Toplam:" })
    }
    if (source.startsWith("Ошибка импорта: ")) {
        val prefix = when (language) { "en" -> "Import error: "; "de" -> "Importfehler: "; else -> "İçe aktarma hatası: " }
        return source.replace("Ошибка импорта: ", prefix)
    }
    if (source.startsWith("HTTP ") && source.contains(" при загрузке подписки")) {
        val suffix = when (language) { "en" -> " while downloading subscription"; "de" -> " beim Laden des Abonnements"; else -> " abonelik indirilirken" }
        return source.replace(" при загрузке подписки", suffix)
    }
    if (source.startsWith("Не удалось загрузить подписку после 2 попыток: ")) {
        val prefix = when (language) { "en" -> "Could not download subscription after 2 attempts: "; "de" -> "Abonnement konnte nach 2 Versuchen nicht geladen werden: "; else -> "Abonelik 2 denemeden sonra indirilemedi: " }
        return source.replace("Не удалось загрузить подписку после 2 попыток: ", prefix)
    }
    if (source.startsWith("Подписка добавлена: +")) {
        val prefix = when (language) { "en" -> "Subscription added: +"; "de" -> "Abonnement hinzugefügt: +"; else -> "Abonelik eklendi: +" }
        return source.replace("Подписка добавлена: +", prefix).replace(" серверов. Всего: ", when (language) { "en" -> " servers. Total: "; "de" -> " Server. Gesamt: "; else -> " sunucu. Toplam: " })
    }
    if (source.startsWith("Ошибка загрузки подписки: ")) {
        val prefix = when (language) { "en" -> "Subscription download error: "; "de" -> "Fehler beim Laden des Abonnements: "; else -> "Abonelik indirme hatası: " }
        return source.replace("Ошибка загрузки подписки: ", prefix)
    }
    if (source.startsWith("Подписка отключена: ")) {
        val prefix = when (language) { "en" -> "Subscription disabled: "; "de" -> "Abonnement deaktiviert: "; else -> "Abonelik devre dışı: " }
        return source.replace("Подписка отключена: ", prefix).replace("её серверы исключены из проверки и авто-выбора.", when (language) { "en" -> "its servers are excluded from checks and auto-select."; "de" -> "ihre Server sind von Prüfungen und der automatischen Auswahl ausgeschlossen."; else -> "sunucuları kontrolden ve otomatik seçimden çıkarıldı." })
    }
    if (source.startsWith("Подписок обновлено: ")) {
        val prefix = when (language) { "en" -> "Subscriptions updated: "; "de" -> "Abonnements aktualisiert: "; else -> "Güncellenen abonelik: " }
        return source.replace("Подписок обновлено: ", prefix).replace("Серверов:", when (language) { "en" -> "Servers:"; "de" -> "Server:"; else -> "Sunucular:" }).replace("Ошибки:", when (language) { "en" -> "Errors:"; "de" -> "Fehler:"; else -> "Hatalar:" })
    }
    if (source.startsWith("Ошибка теста: ")) {
        val prefix = when (language) { "en" -> "Test error: "; "de" -> "Testfehler: "; else -> "Test hatası: " }
        return source.replace("Ошибка теста: ", prefix)
    }
    if (source.startsWith("Удалено недоступных серверов: ")) {
        val prefix = when (language) { "en" -> "Unavailable servers removed: "; "de" -> "Nicht erreichbare Server entfernt: "; else -> "Kullanılamayan sunucular silindi: " }
        return source.replace("Удалено недоступных серверов: ", prefix)
    }
    if (source.startsWith("Такой сервис уже добавлен.")) return when (language) { "en" -> "This service has already been added."; "de" -> "Dieser Dienst wurde bereits hinzugefügt."; else -> "Bu hizmet zaten eklendi." }
    if (source.startsWith("Нет прошедших серверов (")) {
        val prefix = when (language) { "en" -> "No servers passed ("; "de" -> "Keine Server bestanden ("; else -> "Hiçbir sunucu testi geçemedi (" }
        return source.replace("Нет прошедших серверов (", prefix).replace("Причина:", when (language) { "en" -> "Reason:"; "de" -> "Grund:"; else -> "Neden:" })
    }
    if (source.startsWith("Ошибка проверки: ")) {
        val prefix = when (language) { "en" -> "Check error: "; "de" -> "Prüffehler: "; else -> "Kontrol hatası: " }
        return source.replace("Ошибка проверки: ", prefix)
    }
    if (source.startsWith("Проверка завершена. Живых серверов: ")) {
        val prefix = when (language) { "en" -> "Check complete. Live servers: "; "de" -> "Prüfung abgeschlossen. Aktive Server: "; else -> "Kontrol tamamlandı. Çalışan sunucular: " }
        return source.replace("Проверка завершена. Живых серверов: ", prefix)
            .replace("Выбранный сервер сохранён — нажми Пуск, если он прошёл проверку.", when (language) { "en" -> "Selected server saved — tap Connect if it passed the check."; "de" -> "Ausgewählter Server gespeichert — tippe auf Verbinden, wenn er die Prüfung bestanden hat."; else -> "Seçilen sunucu kaydedildi — kontrolü geçtiyse Bağlan'a dokun." })
    }
    if (source.startsWith("Сервер: ") && source.contains("Подключение…")) {
        val prefix = when (language) { "en" -> "Server: "; "de" -> "Server: "; else -> "Sunucu: " }
        return source.replace("Сервер: ", prefix).replace("Подключение…", when (language) { "en" -> "Connecting…"; "de" -> "Verbindung wird hergestellt…"; else -> "Bağlanıyor…" })
    }
    if (source.startsWith("Ошибка libXray: ")) {
        val prefix = when (language) { "en" -> "libXray error: "; "de" -> "libXray-Fehler: "; else -> "libXray hatası: " }
        return source.replace("Ошибка libXray: ", prefix)
    }
    if (source.startsWith("Ошибка запуска · этап: ")) {
        val prefix = when (language) { "en" -> "Startup error · stage: "; "de" -> "Startfehler · Phase: "; else -> "Başlatma hatası · aşama: " }
        return source.replace("Ошибка запуска · этап: ", prefix)
    }
    if (source.startsWith("Ошибка остановки Xray: ")) {
        val prefix = when (language) { "en" -> "Xray shutdown error: "; "de" -> "Fehler beim Beenden von Xray: "; else -> "Xray durdurma hatası: " }
        return source.replace("Ошибка остановки Xray: ", prefix)
    }
    if (source.startsWith("TUN создан, fd=")) {
        val prefix = when (language) { "en" -> "TUN created, fd="; "de" -> "TUN erstellt, fd="; else -> "TUN oluşturuldu, fd=" }
        return source.replace("TUN создан, fd=", prefix)
    }
    if (source.startsWith("Неизвестный режим маршрутизации: ")) {
        val prefix = when (language) { "en" -> "Unknown routing mode: "; "de" -> "Unbekannter Routing-Modus: "; else -> "Bilinmeyen yönlendirme modu: " }
        return source.replace("Неизвестный режим маршрутизации: ", prefix)
    }
    if (source.startsWith("Частично доступен: ")) {
        val prefix = when (language) { "en" -> "Partially reachable: "; "de" -> "Teilweise erreichbar: "; else -> "Kısmen erişilebilir: " }
        return source.replace("Частично доступен: ", prefix).replace(" проверок", when (language) { "en" -> " checks"; "de" -> " Prüfungen"; else -> " kontrol" })
    }
    if (source == "Все сервисы доступны") return when (language) { "en" -> "All services reachable"; "de" -> "Alle Dienste erreichbar"; else -> "Tüm hizmetlere erişiliyor" }
    if (source == "Нет успешных ответов") return when (language) { "en" -> "No successful responses"; "de" -> "Keine erfolgreichen Antworten"; else -> "Başarılı yanıt yok" }
    translations[source]?.let { return it }
    if (source.startsWith("Проверка серверов:")) {
        val prefix = when (language) { "en" -> "Server check:"; "de" -> "Serverprüfung:"; else -> "Sunucu kontrolü:" }
        return source.replace("Проверка серверов:", prefix)
    }
    if (source.startsWith("Пакет ")) {
        return source.replace("Пакет", when (language) { "en" -> "Batch"; "de" -> "Paket"; else -> "Paket" })
            .replace("серверов в пакете", when (language) { "en" -> "servers in batch"; "de" -> "Server im Paket"; else -> "paketteki sunucular" })
            .replace("готово:", when (language) { "en" -> "done:"; "de" -> "fertig:"; else -> "tamamlandı:" })
            .replace("общий прогресс:", when (language) { "en" -> "overall progress:"; "de" -> "Gesamtfortschritt:"; else -> "genel ilerleme:" })
    }
    return source
}

fun resolveOnPulseLanguage(systemLanguage: String): String =
    systemLanguage.lowercase().substringBefore('-').let { if (it in setOf("ru", "en", "de", "tr")) it else "ru" }

fun onPulseLanguageName(code: String): String = when (code) {
    "en" -> "English"
    "de" -> "Deutsch"
    "tr" -> "Türkçe"
    else -> "Русский"
}
