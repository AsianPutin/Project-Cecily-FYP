import re

with open(r'C:\Users\Dingus\Documents\I-CATS STUFF BSE COURSE\Semester 7\IT Project 2 [BSE 7024]\FYP SHIT old\airport_codes_text.txt', 'r', encoding='utf-8') as f:
    lines = f.readlines()

airports = {}
coords = {
    'KUL': (2.7456, 101.7072, 'Kuala Lumpur', 'Malaysia'),
    'KCH': (1.4847, 110.3469, 'Kuching', 'Malaysia'),
    'BKI': (5.9372, 116.0513, 'Kota Kinabalu', 'Malaysia'),
    'PEN': (5.2971, 100.2769, 'Penang', 'Malaysia'),
    'JHB': (1.6413, 103.6696, 'Johor Bahru', 'Malaysia'),
    'MYY': (4.3220, 113.9870, 'Miri', 'Malaysia'),
    'SBW': (2.2611, 111.9858, 'Sibu', 'Malaysia'),
    'BWN': (4.9442, 114.9283, 'Bandar Seri Begawan', 'Brunei'),
    'CGK': (-6.1256, 106.6558, 'Jakarta', 'Indonesia'),
    'SUB': (-7.3798, 112.7875, 'Surabaya', 'Indonesia'),
    'DPS': (-8.7482, 115.1672, 'Bali', 'Indonesia'),
    'KNO': (3.6422, 98.8753, 'Medan', 'Indonesia'),
    'YIA': (-7.9075, 110.0536, 'Yogyakarta', 'Indonesia'),
    'SIN': (1.3644, 103.9915, 'Singapore', 'Singapore'),
    'BKK': (13.6900, 100.7501, 'Bangkok', 'Thailand'),
    'DMK': (13.9126, 100.6067, 'Bangkok', 'Thailand'),
    'HKT': (8.1132, 98.3169, 'Phuket', 'Thailand'),
    'SGN': (10.8188, 106.6519, 'Ho Chi Minh City', 'Vietnam'),
    'HAN': (21.2212, 105.8072, 'Hanoi', 'Vietnam'),
    'MNL': (14.5086, 121.0194, 'Manila', 'Philippines'),
    'HKG': (22.3080, 113.9185, 'Hong Kong', 'Hong Kong'),
    'TPE': (25.0797, 121.2342, 'Taipei', 'Taiwan'),
    'ICN': (37.4602, 126.4407, 'Seoul', 'South Korea'),
    'NRT': (35.7720, 140.3929, 'Tokyo', 'Japan'),
    'HND': (35.5494, 139.7798, 'Tokyo', 'Japan'),
    'KIX': (34.4320, 135.2304, 'Osaka', 'Japan'),
    'SYD': (-33.9461, 151.1772, 'Sydney', 'Australia'),
    'MEL': (-37.6690, 144.8410, 'Melbourne', 'Australia'),
    'PER': (-31.9403, 115.9672, 'Perth', 'Australia'),
    'AKL': (-37.0082, 174.7850, 'Auckland', 'New Zealand'),
    'DXB': (25.2532, 55.3657, 'Dubai', 'UAE'),
    'DOH': (25.2611, 51.5650, 'Doha', 'Qatar'),
    'LHR': (51.4700, -0.4543, 'London', 'United Kingdom'),
    'CDG': (49.0097, 2.5479, 'Paris', 'France'),
    'AMS': (52.3105, 4.7683, 'Amsterdam', 'Netherlands'),
    'FRA': (50.0379, 8.5622, 'Frankfurt', 'Germany'),
    'JFK': (40.6413, -73.7781, 'New York', 'United States'),
    'LAX': (33.9416, -118.4085, 'Los Angeles', 'United States'),
    'SFO': (37.6213, -122.3790, 'San Francisco', 'United States'),
    'YVR': (49.1967, -123.1815, 'Vancouver', 'Canada')
}

pattern = re.compile(r'([A-Za-z0-9\s,\.\-\/\’\']+?)\s+([A-Z]{3})\s+([A-Z]{3})')
for line in lines:
    m = pattern.search(line)
    if m:
        city = m.group(1).strip()
        code = m.group(3).strip()
        if len(code) == 3 and code not in ['IATA', 'COD', 'PAG']:
            clean_city = re.sub(r'^[0-9\s]+', '', city).strip()
            clean_city = re.sub(r'C iudad.*', '', clean_city).strip()
            if clean_city and len(clean_city) > 1:
                airports[code] = clean_city

java_lines = [
    'package com.app.projectcecily;',
    '',
    'import org.osmdroid.util.GeoPoint;',
    'import java.util.HashMap;',
    'import java.util.Map;',
    '',
    'public class AirportResolver {',
    '',
    '    public static class Airport {',
    '        public String iata;',
    '        public String city;',
    '        public String country;',
    '        public GeoPoint location;',
    '',
    '        public Airport(String iata, String city, String country, double lat, double lon) {',
    '            this.iata = iata;',
    '            this.city = city;',
    '            this.country = country;',
    '            if (lat != 0 || lon != 0) {',
    '                this.location = new GeoPoint(lat, lon);',
    '            }',
    '        }',
    '    }',
    '',
    '    private static final Map<String, Airport> DATABASE = new HashMap<>();',
    '',
    '    static {'
]

for code, (lat, lon, city, country) in coords.items():
    city_esc = city.replace('"', '\\"')
    country_esc = country.replace('"', '\\"')
    java_lines.append(f'        add("{code}", "{city_esc}", "{country_esc}", {lat}, {lon});')

for code, city in airports.items():
    if code not in coords:
        city_esc = city.replace('"', '\\"')
        java_lines.append(f'        add("{code}", "{city_esc}", "", 0, 0);')

java_lines.extend([
    '    }',
    '',
    '    private static void add(String iata, String city, String country, double lat, double lon) {',
    '        DATABASE.put(iata.toUpperCase(), new Airport(iata, city, country, lat, lon));',
    '    }',
    '',
    '    public static Airport getAirport(String iata) {',
    '        if (iata == null || iata.trim().isEmpty()) return null;',
    '        return DATABASE.get(iata.trim().toUpperCase());',
    '    }',
    '',
    '    public static GeoPoint getGeoPoint(String iata) {',
    '        Airport ap = getAirport(iata);',
    '        if (ap != null && ap.location != null) return ap.location;',
    '        return null;',
    '    }',
    '',
    '    public static String getCity(String iata, String fallbackCity) {',
    '        Airport ap = getAirport(iata);',
    '        if (ap != null && ap.city != null && !ap.city.trim().isEmpty()) return ap.city;',
    '        if (fallbackCity != null && !fallbackCity.trim().isEmpty() && !"Arrival".equalsIgnoreCase(fallbackCity.trim())) return fallbackCity.trim();',
    '        return iata != null ? iata.toUpperCase() : "Unknown";',
    '    }',
    '',
    '    public static String resolveCityAndCountry(String iata, String fallbackCity) {',
    '        Airport ap = getAirport(iata);',
    '        if (ap != null && ap.city != null && !ap.city.trim().isEmpty()) {',
    '            if (ap.country != null && !ap.country.trim().isEmpty()) {',
    '                return ap.city + ", " + ap.country;',
    '            }',
    '            return ap.city;',
    '        }',
    '        if (fallbackCity != null && !fallbackCity.trim().isEmpty() && !"Arrival".equalsIgnoreCase(fallbackCity.trim())) {',
    '            String clean = fallbackCity.trim();',
    '            if (clean.contains(",")) return clean;',
    '            return clean;',
    '        }',
    '        return iata != null && !iata.trim().isEmpty() ? iata.trim().toUpperCase() : "Unknown City";',
    '    }',
    '}'
])

java_code = '\n'.join(java_lines)
out_path = r'C:\Users\Dingus\Documents\I-CATS STUFF BSE COURSE\Semester 7\IT Project 2 [BSE 7024]\FYP SHIT old\app\src\main\java\com\app\projectcecily\AirportResolver.java'
with open(out_path, 'w', encoding='utf-8') as f:
    f.write(java_code)
print('Successfully generated AirportResolver.java with', len(java_lines), 'lines.')
