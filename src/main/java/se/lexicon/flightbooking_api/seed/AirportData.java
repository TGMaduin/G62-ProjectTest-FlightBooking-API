package se.lexicon.flightbooking_api.seed;

import java.util.Arrays;
import java.util.List;

public final class AirportData {

    private AirportData() {
    }

    public record Definition(
            String code,
            String name,
            String city,
            String country,
            String timeZone,
            double latitude,
            double longitude
    ) {
    }

    public static List<Definition> all() {
        return DATA.lines()
                .filter(line -> !line.isBlank())
                .map(AirportData::parse)
                .toList();
    }

    private static Definition parse(String line) {
        String[] p = Arrays.stream(line.split("\\|"))
                .map(String::trim)
                .toArray(String[]::new);

        return new Definition(
                p[0], p[1], p[2], p[3], p[4],
                Double.parseDouble(p[5]),
                Double.parseDouble(p[6])
        );
    }

    private static final String DATA = """
            ARN|Stockholm Arlanda Airport|Stockholm|Sweden|Europe/Stockholm|59.65|17.92
            GOT|Gothenburg Landvetter Airport|Gothenburg|Sweden|Europe/Stockholm|57.66|12.28
            MMX|Malmo Airport|Malmo|Sweden|Europe/Stockholm|55.54|13.38
            LLA|Lulea Airport|Lulea|Sweden|Europe/Stockholm|65.54|22.12
            UME|Umea Airport|Umea|Sweden|Europe/Stockholm|63.79|20.28
            CPH|Copenhagen Airport|Copenhagen|Denmark|Europe/Copenhagen|55.62|12.65
            BLL|Billund Airport|Billund|Denmark|Europe/Copenhagen|55.74|9.15
            OSL|Oslo Gardermoen Airport|Oslo|Norway|Europe/Oslo|60.19|11.10
            BGO|Bergen Airport|Bergen|Norway|Europe/Oslo|60.29|5.22
            HEL|Helsinki Airport|Helsinki|Finland|Europe/Helsinki|60.32|24.96
            KEF|Keflavik International Airport|Reykjavik|Iceland|Atlantic/Reykjavik|63.99|-22.62
            LHR|London Heathrow Airport|London|United Kingdom|Europe/London|51.47|-0.45
            LGW|London Gatwick Airport|London|United Kingdom|Europe/London|51.15|-0.19
            STN|London Stansted Airport|London|United Kingdom|Europe/London|51.89|0.24
            MAN|Manchester Airport|Manchester|United Kingdom|Europe/London|53.35|-2.27
            EDI|Edinburgh Airport|Edinburgh|United Kingdom|Europe/London|55.95|-3.37
            DUB|Dublin Airport|Dublin|Ireland|Europe/Dublin|53.42|-6.27
            AMS|Amsterdam Schiphol Airport|Amsterdam|Netherlands|Europe/Amsterdam|52.31|4.77
            BRU|Brussels Airport|Brussels|Belgium|Europe/Brussels|50.90|4.48
            CDG|Paris Charles de Gaulle Airport|Paris|France|Europe/Paris|49.01|2.55
            ORY|Paris Orly Airport|Paris|France|Europe/Paris|48.73|2.36
            NCE|Nice Cote d'Azur Airport|Nice|France|Europe/Paris|43.66|7.22
            LYS|Lyon Saint Exupery Airport|Lyon|France|Europe/Paris|45.73|5.08
            FRA|Frankfurt Airport|Frankfurt|Germany|Europe/Berlin|50.04|8.57
            MUC|Munich Airport|Munich|Germany|Europe/Berlin|48.35|11.79
            BER|Berlin Brandenburg Airport|Berlin|Germany|Europe/Berlin|52.37|13.50
            HAM|Hamburg Airport|Hamburg|Germany|Europe/Berlin|53.63|9.99
            DUS|Dusseldorf Airport|Dusseldorf|Germany|Europe/Berlin|51.29|6.77
            ZRH|Zurich Airport|Zurich|Switzerland|Europe/Zurich|47.46|8.55
            GVA|Geneva Airport|Geneva|Switzerland|Europe/Zurich|46.24|6.11
            VIE|Vienna International Airport|Vienna|Austria|Europe/Vienna|48.11|16.57
            MAD|Madrid Barajas Airport|Madrid|Spain|Europe/Madrid|40.47|-3.56
            BCN|Barcelona El Prat Airport|Barcelona|Spain|Europe/Madrid|41.30|2.08
            AGP|Malaga Airport|Malaga|Spain|Europe/Madrid|36.67|-4.50
            PMI|Palma de Mallorca Airport|Palma|Spain|Europe/Madrid|39.55|2.74
            LIS|Humberto Delgado Airport|Lisbon|Portugal|Europe/Lisbon|38.77|-9.13
            OPO|Porto Airport|Porto|Portugal|Europe/Lisbon|41.24|-8.68
            FCO|Rome Fiumicino Airport|Rome|Italy|Europe/Rome|41.80|12.25
            MXP|Milan Malpensa Airport|Milan|Italy|Europe/Rome|45.63|8.72
            BGY|Bergamo Airport|Bergamo|Italy|Europe/Rome|45.67|9.70
            VCE|Venice Marco Polo Airport|Venice|Italy|Europe/Rome|45.51|12.35
            NAP|Naples International Airport|Naples|Italy|Europe/Rome|40.89|14.29
            ATH|Athens International Airport|Athens|Greece|Europe/Athens|37.94|23.94
            SKG|Thessaloniki Airport|Thessaloniki|Greece|Europe/Athens|40.52|22.97
            HER|Heraklion Airport|Heraklion|Greece|Europe/Athens|35.34|25.18
            PRG|Vaclav Havel Airport|Prague|Czech Republic|Europe/Prague|50.10|14.26
            WAW|Warsaw Chopin Airport|Warsaw|Poland|Europe/Warsaw|52.17|20.97
            KRK|Krakow Airport|Krakow|Poland|Europe/Warsaw|50.08|19.78
            BUD|Budapest Airport|Budapest|Hungary|Europe/Budapest|47.43|19.26
            RIX|Riga International Airport|Riga|Latvia|Europe/Riga|56.92|23.97
            TLL|Tallinn Airport|Tallinn|Estonia|Europe/Tallinn|59.41|24.83
            VNO|Vilnius Airport|Vilnius|Lithuania|Europe/Vilnius|54.63|25.29
            OTP|Henri Coanda Airport|Bucharest|Romania|Europe/Bucharest|44.57|26.08
            SOF|Sofia Airport|Sofia|Bulgaria|Europe/Sofia|42.70|23.41
            ZAG|Zagreb Airport|Zagreb|Croatia|Europe/Zagreb|45.74|16.07
            BEG|Belgrade Nikola Tesla Airport|Belgrade|Serbia|Europe/Belgrade|44.82|20.31
            IST|Istanbul Airport|Istanbul|Turkey|Europe/Istanbul|41.28|28.75
            SAW|Sabiha Gokcen Airport|Istanbul|Turkey|Europe/Istanbul|40.90|29.31
            JFK|John F Kennedy International Airport|New York|United States|America/New_York|40.64|-73.78
            EWR|Newark Liberty International Airport|New York|United States|America/New_York|40.69|-74.17
            BOS|Boston Logan Airport|Boston|United States|America/New_York|42.36|-71.01
            IAD|Washington Dulles Airport|Washington|United States|America/New_York|38.95|-77.46
            ORD|Chicago O'Hare Airport|Chicago|United States|America/Chicago|41.98|-87.90
            MIA|Miami International Airport|Miami|United States|America/New_York|25.80|-80.29
            ATL|Hartsfield Jackson Atlanta Airport|Atlanta|United States|America/New_York|33.64|-84.43
            DFW|Dallas Fort Worth Airport|Dallas|United States|America/Chicago|32.90|-97.04
            LAX|Los Angeles International Airport|Los Angeles|United States|America/Los_Angeles|33.94|-118.41
            SFO|San Francisco International Airport|San Francisco|United States|America/Los_Angeles|37.62|-122.38
            SEA|Seattle Tacoma Airport|Seattle|United States|America/Los_Angeles|47.45|-122.31
            YYZ|Toronto Pearson Airport|Toronto|Canada|America/Toronto|43.68|-79.63
            YUL|Montreal Trudeau Airport|Montreal|Canada|America/Toronto|45.47|-73.74
            YVR|Vancouver International Airport|Vancouver|Canada|America/Vancouver|49.19|-123.18
            MEX|Mexico City International Airport|Mexico City|Mexico|America/Mexico_City|19.44|-99.07
            GRU|Sao Paulo Guarulhos Airport|Sao Paulo|Brazil|America/Sao_Paulo|-23.43|-46.47
            EZE|Ezeiza International Airport|Buenos Aires|Argentina|America/Argentina/Buenos_Aires|-34.82|-58.54
            SCL|Santiago International Airport|Santiago|Chile|America/Santiago|-33.39|-70.79
            BOG|El Dorado International Airport|Bogota|Colombia|America/Bogota|4.70|-74.15
            LIM|Jorge Chavez International Airport|Lima|Peru|America/Lima|-12.02|-77.11
            DXB|Dubai International Airport|Dubai|United Arab Emirates|Asia/Dubai|25.25|55.36
            AUH|Zayed International Airport|Abu Dhabi|United Arab Emirates|Asia/Dubai|24.43|54.65
            DOH|Hamad International Airport|Doha|Qatar|Asia/Qatar|25.27|51.61
            RUH|King Khalid International Airport|Riyadh|Saudi Arabia|Asia/Riyadh|24.96|46.70
            AMM|Queen Alia International Airport|Amman|Jordan|Asia/Amman|31.72|35.99
            CAI|Cairo International Airport|Cairo|Egypt|Africa/Cairo|30.12|31.41
            CMN|Mohammed V International Airport|Casablanca|Morocco|Africa/Casablanca|33.37|-7.59
            ADD|Addis Ababa Bole Airport|Addis Ababa|Ethiopia|Africa/Addis_Ababa|8.98|38.80
            JNB|O R Tambo International Airport|Johannesburg|South Africa|Africa/Johannesburg|-26.14|28.25
            CPT|Cape Town International Airport|Cape Town|South Africa|Africa/Johannesburg|-33.97|18.60
            DEL|Indira Gandhi International Airport|Delhi|India|Asia/Kolkata|28.56|77.10
            BOM|Chhatrapati Shivaji Maharaj Airport|Mumbai|India|Asia/Kolkata|19.09|72.87
            BKK|Suvarnabhumi Airport|Bangkok|Thailand|Asia/Bangkok|13.69|100.75
            SIN|Singapore Changi Airport|Singapore|Singapore|Asia/Singapore|1.36|103.99
            HKG|Hong Kong International Airport|Hong Kong|China|Asia/Hong_Kong|22.31|113.91
            PEK|Beijing Capital Airport|Beijing|China|Asia/Shanghai|40.08|116.58
            PVG|Shanghai Pudong Airport|Shanghai|China|Asia/Shanghai|31.14|121.81
            HND|Tokyo Haneda Airport|Tokyo|Japan|Asia/Tokyo|35.55|139.78
            NRT|Narita International Airport|Tokyo|Japan|Asia/Tokyo|35.77|140.39
            ICN|Incheon International Airport|Seoul|South Korea|Asia/Seoul|37.46|126.44
            SYD|Sydney Kingsford Smith Airport|Sydney|Australia|Australia/Sydney|-33.95|151.18
            MEL|Melbourne Airport|Melbourne|Australia|Australia/Melbourne|-37.67|144.84
            """;
}