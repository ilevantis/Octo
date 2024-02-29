# Setup

## Tariff & region code
### Tariff code
Currently there are two agile tariff codes, `AGILE-FLEX-22-11-25` & `AGILE-FLEX-BB-23-02-08`.

The `BB` code is for Octopus customers that came from Bulb. Most customers will use the former code.

Your region code is dependent on where you live - [Map (Wikipedia)](https://en.wikipedia.org/wiki/Meter_Point_Administration_Number#Distributor_ID) / [Map (Wikiless)](https://wikiless.org/wiki/Meter_Point_Administration_Number#Distributor_ID) (see `GSP Group ID` column)

## API Key
Supplying an API key will allow you to see the usage screen which will display half-hourly usage (cost, kWh & tariff price).

### ⚠️ Warning
Giving people your API key can be dangerous - it is possible to [query your full address & more](https://api.octopus.energy/v1/graphql/#query=query%20GetPropertyDetails(%24accountNumber%3A%20String!)%20%7B%0A%20%20account(accountNumber%3A%20%24accountNumber)%20%7B%0A%20%20%20%20properties%20%7B%0A%20%20%20%20%20%20address%0A%20%20%20%20%7D%0A%20%20%7D%0A%7D&operationName=GetPropertyDetails&variables=).

Octo does **NOT** ever request this information, only MPAN & serial number (needed for usage requests). The GraphQL mutations & queries can be seen [here](../app/src/main/java/dev/bg/octo/repository/OctopusRepositoryImpl.kt#L215).

## MPAN & Serial Number
Both of these values can be fetched automatically by Octo or you can input them manually (found under your Octopus account details).

## Notifications
Octo currently has two notification providers:
- Local provider (phone schedules notifications locally)
- [ntfy](https://ntfy.sh)

Using ntfy is likely to be more reliable if you require accuracy.

If you would like to receive notifications via FCM, use ntfy Play Store build with the official ntfy instance.

### ntfy
- Instance URL is processed as `https://your.ntfy.instance/optional_topic_name`
- If no topic is provided, it will fallback to `octo_{region_code}`

### Limitations
- Local notifications can be slightly delayed due to Android scheduling (if this is the case, there is an option in the settings to try and improve the latency at the cost of higher battery usage)
- ntfy notifications cannot be cancelled

## Widgets
Octo has widgets to show tariff information on your home screen, this is periodically updated and can be refreshed by tapping on the widget or opening Octo.