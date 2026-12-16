package se.lexicon.flightbooking_api.seed;

import java.util.List;

public final class AirlineData {

    private AirlineData() {
    }

    public record Definition(
            String code,
            String name,
            String country,
            double priceFactor
    ) {
    }

    public static List<Definition> all() {
        return DATA.lines()
                .filter(line -> !line.isBlank())
                .map(line -> {
                    String[] p = line.split("\\|");

                    return new Definition(
                            p[0],
                            p[1],
                            p[2],
                            Double.parseDouble(p[3])
                    );
                })
                .toList();
    }

    private static final String DATA = """
            SK|Scandinavian Airlines|Sweden|1.00
            DY|Norwegian|Norway|0.75
            D8|Norwegian Air Sweden|Sweden|0.75
            AY|Finnair|Finland|1.00
            FI|Icelandair|Iceland|1.00
            BA|British Airways|United Kingdom|1.00
            U2|easyJet|United Kingdom|0.75
            FR|Ryanair|Ireland|0.75
            EI|Aer Lingus|Ireland|1.00
            KL|KLM|Netherlands|1.00
            SN|Brussels Airlines|Belgium|1.00
            AF|Air France|France|1.00
            LH|Lufthansa|Germany|1.00
            EW|Eurowings|Germany|0.75
            LX|Swiss International Air Lines|Switzerland|1.20
            OS|Austrian Airlines|Austria|1.00
            IB|Iberia|Spain|1.00
            VY|Vueling|Spain|0.75
            TP|TAP Air Portugal|Portugal|1.00
            AZ|ITA Airways|Italy|1.00
            A3|Aegean Airlines|Greece|1.00
            LO|LOT Polish Airlines|Poland|1.00
            W6|Wizz Air|Hungary|0.75
            TK|Turkish Airlines|Turkey|1.00
            EK|Emirates|United Arab Emirates|1.20
            QR|Qatar Airways|Qatar|1.20
            SQ|Singapore Airlines|Singapore|1.20
            UA|United Airlines|United States|1.00
            DL|Delta Air Lines|United States|1.00
            AC|Air Canada|Canada|1.00
            """;
}