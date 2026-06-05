#!/usr/bin/env python3
"""
Large seed script — generates and inserts 5000 meaningful communities.
Run: python3 seed_communities_large.py
"""

import json, uuid, time, base64, random
import urllib.request, urllib.error

BASE_URL = "http://localhost:8081/v1/api/communities/createCommunity"
AUTH = base64.b64encode(b"admin:admin123").decode()
TARGET = 5000

# ── Locations ─────────────────────────────────────────────────────────────────
LOCATIONS = [
    # India — metros & tier-2
    "Mumbai, India", "Delhi, India", "Bangalore, India", "Chennai, India",
    "Hyderabad, India", "Pune, India", "Kolkata, India", "Ahmedabad, India",
    "Jaipur, India", "Surat, India", "Lucknow, India", "Kanpur, India",
    "Nagpur, India", "Indore, India", "Bhopal, India", "Patna, India",
    "Vadodara, India", "Coimbatore, India", "Visakhapatnam, India", "Kochi, India",
    "Thiruvananthapuram, India", "Madurai, India", "Agra, India", "Varanasi, India",
    "Amritsar, India", "Chandigarh, India", "Dehradun, India", "Mysore, India",
    "Srinagar, India", "Guwahati, India", "Bhubaneswar, India", "Mangalore, India",
    "Nashik, India", "Aurangabad, India", "Rajkot, India", "Jodhpur, India",
    "Udaipur, India", "Darjeeling, India", "Shimla, India", "Ooty, India",
    "Pondicherry, India", "Goa, India", "Ranchi, India", "Raipur, India",
    "Hubli, India", "Belgaum, India", "Tirupati, India", "Vijayawada, India",
    "Guntur, India", "Salem, India", "Trichy, India", "Vellore, India",
    "Thrissur, India", "Kozhikode, India", "Allahabad, India", "Meerut, India",
    "Gwalior, India", "Jodhpur, India", "Kota, India", "Bikaner, India",
    # USA
    "New York, NY", "Los Angeles, CA", "Chicago, IL", "Houston, TX",
    "Phoenix, AZ", "Philadelphia, PA", "San Antonio, TX", "San Diego, CA",
    "Dallas, TX", "San Jose, CA", "Austin, TX", "Jacksonville, FL",
    "San Francisco, CA", "Columbus, OH", "Seattle, WA", "Denver, CO",
    "Washington, DC", "Nashville, TN", "Oklahoma City, OK", "Boston, MA",
    "Portland, OR", "Las Vegas, NV", "Memphis, TN", "Atlanta, GA",
    "Miami, FL", "Minneapolis, MN", "New Orleans, LA", "Cleveland, OH",
    "Raleigh, NC", "Tampa, FL", "Pittsburgh, PA", "Sacramento, CA",
    "Salt Lake City, UT", "Tucson, AZ", "Kansas City, MO", "Detroit, MI",
    "Charlotte, NC", "Indianapolis, IN", "Louisville, KY", "Baltimore, MD",
    # Europe
    "London, UK", "Paris, France", "Berlin, Germany", "Madrid, Spain",
    "Rome, Italy", "Amsterdam, Netherlands", "Barcelona, Spain", "Vienna, Austria",
    "Stockholm, Sweden", "Oslo, Norway", "Copenhagen, Denmark", "Zurich, Switzerland",
    "Brussels, Belgium", "Lisbon, Portugal", "Athens, Greece", "Warsaw, Poland",
    "Prague, Czech Republic", "Budapest, Hungary", "Dublin, Ireland", "Helsinki, Finland",
    # Asia-Pacific
    "Tokyo, Japan", "Shanghai, China", "Beijing, China", "Seoul, South Korea",
    "Singapore", "Sydney, Australia", "Melbourne, Australia", "Bangkok, Thailand",
    "Kuala Lumpur, Malaysia", "Jakarta, Indonesia", "Manila, Philippines",
    "Hong Kong", "Taipei, Taiwan", "Osaka, Japan", "Kyoto, Japan",
    "Ho Chi Minh City, Vietnam", "Hanoi, Vietnam", "Colombo, Sri Lanka",
    "Dhaka, Bangladesh", "Kathmandu, Nepal", "Islamabad, Pakistan",
    # Middle East & Africa
    "Dubai, UAE", "Abu Dhabi, UAE", "Riyadh, Saudi Arabia", "Istanbul, Turkey",
    "Cairo, Egypt", "Nairobi, Kenya", "Lagos, Nigeria", "Johannesburg, South Africa",
    "Cape Town, South Africa", "Casablanca, Morocco", "Accra, Ghana",
    # Americas
    "Toronto, Canada", "Vancouver, Canada", "Montreal, Canada", "Calgary, Canada",
    "São Paulo, Brazil", "Rio de Janeiro, Brazil", "Buenos Aires, Argentina",
    "Bogotá, Colombia", "Lima, Peru", "Santiago, Chile", "Mexico City, Mexico",
    "Guadalajara, Mexico", "Manaus, Brazil", "Medellín, Colombia",
]

# ── Community type weights per region ────────────────────────────────────────
def pick_type(location):
    if "India" in location:
        return random.choice(["REGIONAL", "ETHNIC", "REGIONAL", "RELIGIOUS",
                               "SOCIO_CULTURAL", "GEOGRAPHICAL", "LINGUISTIC"])
    elif any(x in location for x in [", Japan", ", Korea", ", China", ", Taiwan"]):
        return random.choice(["LINGUISTIC", "GEOGRAPHICAL", "ETHNIC", "SOCIO_CULTURAL"])
    elif any(x in location for x in ["France", "Germany", "Spain", "Italy", "Portugal"]):
        return random.choice(["LINGUISTIC", "GEOGRAPHICAL", "SOCIO_CULTURAL", "REGIONAL"])
    else:
        return random.choice(["GEOGRAPHICAL", "SOCIO_CULTURAL", "REGIONAL", "ETHNIC"])

# ── Per-category name components & keyword pools ──────────────────────────────
# Each keyword is guaranteed 3-17 chars

CATEGORIES = {
    "FOOD_AND_BEVERAGES": {
        "nouns": ["Foodies", "Kitchen", "Chefs", "Cooks", "Tasters", "Brewers",
                  "Bakers", "Grillers", "Diners", "Gourmets", "Eaters", "Feasters",
                  "Harvesters", "Vendors", "Traders", "Farmers"],
        "adjectives": ["Organic", "Artisan", "Street", "Heritage", "Regional",
                       "Traditional", "Modern", "Vegan", "Spicy", "Sweet",
                       "Fermented", "Farm-Fresh", "Local", "Fusion", "Craft"],
        "keyword_sets": [
            ["organic", "local-farm", "seasonal", "fresh", "healthy", "natural", "vegan"],
            ["spices", "herbs", "flavors", "cooking", "recipe", "cuisine", "taste"],
            ["craft-beer", "brewing", "hops", "fermented", "yeast", "barrel", "ale"],
            ["baking", "sourdough", "pastry", "flour", "yeast", "artisan", "oven"],
            ["street-food", "snacks", "savory", "spicy", "vendor", "market", "pop-up"],
            ["wine", "vineyard", "tasting", "vintage", "grapes", "cellar", "pairing"],
            ["seafood", "fishing", "ocean", "prawns", "oysters", "grilling", "fresh"],
            ["vegan", "plant-based", "tofu", "legumes", "grains", "dairy-free", "whole"],
            ["coffee", "espresso", "roasting", "beans", "barista", "brewing", "latte"],
            ["tea", "herbal", "infusion", "green-tea", "ceremony", "blending", "chai"],
            ["dairy", "cheese", "yogurt", "butter", "cream", "milk", "cultured"],
            ["barbecue", "smoking", "grilling", "ribs", "brisket", "rub", "charcoal"],
            ["desserts", "sweets", "chocolate", "pastry", "candy", "ice-cream", "sugar"],
            ["vegetarian", "dal", "lentils", "pulses", "curries", "thali", "greens"],
            ["fermented", "pickles", "kimchi", "sauerkraut", "miso", "kombucha", "probiotic"],
        ],
    },
    "HEALTH_AND_WELLNESS": {
        "nouns": ["Wellness", "Fitness", "Runners", "Yogis", "Athletes", "Healers",
                  "Trainers", "Cyclists", "Swimmers", "Hikers", "Walkers", "Practitioners"],
        "adjectives": ["Urban", "Holistic", "Active", "Mindful", "Natural", "Outdoor",
                       "Indoor", "Senior", "Youth", "Women", "Men", "Corporate"],
        "keyword_sets": [
            ["yoga", "meditation", "mindful", "breathing", "balance", "wellness", "studio"],
            ["running", "marathon", "jogging", "endurance", "training", "pace", "track"],
            ["cycling", "road-bike", "trail", "cardio", "outdoor", "commute", "gear"],
            ["swimming", "pool", "open-water", "laps", "stroke", "endurance", "diving"],
            ["nutrition", "diet", "macros", "protein", "vitamins", "meal-prep", "healthy"],
            ["mental-health", "therapy", "anxiety", "support", "mindful", "healing", "calm"],
            ["strength", "lifting", "weights", "gym", "muscle", "barbell", "squat"],
            ["crossfit", "functional", "WOD", "burpees", "conditioning", "box", "HIIT"],
            ["hiking", "trekking", "trail", "nature", "outdoor", "backpack", "summit"],
            ["ayurveda", "herbal", "dosha", "cleanse", "prakruti", "herbs", "holistic"],
            ["pilates", "core", "posture", "reformer", "stretching", "balance", "flex"],
            ["sleep", "recovery", "biohack", "circadian", "napping", "stress", "rest"],
            ["detox", "juicing", "fasting", "cleanse", "greens", "water", "reset"],
            ["dance", "zumba", "aerobics", "rhythm", "cardio", "moves", "classes"],
            ["elderly", "senior", "mobility", "gentle", "chair-yoga", "care", "aging"],
        ],
    },
    "FASHION_AND_LIFESTYLE": {
        "nouns": ["Designers", "Stylists", "Fashionistas", "Weavers", "Tailors",
                  "Crafters", "Collectors", "Trendsetters", "Artists", "Shoppers"],
        "adjectives": ["Sustainable", "Vintage", "Modern", "Ethnic", "Luxury",
                       "Streetwear", "Handloom", "Minimalist", "Boho", "Classic"],
        "keyword_sets": [
            ["sustainable", "eco-fashion", "slow-fashion", "ethical", "circular", "resale", "upcycle"],
            ["vintage", "thrift", "secondhand", "retro", "classic", "preloved", "antique"],
            ["streetwear", "sneakers", "drops", "hype", "hoodie", "graphic", "urban"],
            ["handloom", "weaving", "artisan", "cotton", "silk", "loom", "natural-dye"],
            ["luxury", "designer", "couture", "bespoke", "exclusive", "premium", "brand"],
            ["ethnic", "traditional", "cultural", "heritage", "saree", "lehenga", "kurta"],
            ["minimalist", "capsule", "basics", "neutral", "clean", "simple", "quality"],
            ["boho", "bohemian", "festival", "fringe", "floral", "earthy", "free"],
            ["denim", "jeans", "denim-jacket", "raw-denim", "indigo", "washed", "selvedge"],
            ["accessories", "bags", "scarves", "hats", "belts", "sunglasses", "jewelry"],
        ],
    },
    "ELECTRONICS_AND_GADGETS": {
        "nouns": ["Makers", "Hackers", "Builders", "Coders", "Engineers",
                  "Geeks", "Techies", "Innovators", "Tinkerers", "Hobbyists"],
        "adjectives": ["Digital", "Smart", "Open-Source", "DIY", "Wireless",
                       "Mobile", "Embedded", "Cloud", "Robotics", "Gaming"],
        "keyword_sets": [
            ["arduino", "raspberry-pi", "IoT", "sensors", "open-source", "maker", "proto"],
            ["gaming", "esports", "console", "streaming", "controller", "monitor", "fps"],
            ["photography", "mirrorless", "camera", "lens", "editing", "raw", "tripod"],
            ["drone", "fpv-racing", "aerial-photo", "DJI-drone", "payload", "hovering", "film"],
            ["smart-home", "automation", "Alexa", "HomeKit", "lights", "thermostat", "hub"],
            ["ham-radio", "antenna", "frequency", "signal", "shortwave", "morse", "band"],
            ["3d-printing", "FDM-print", "resin", "slicer", "filament", "CAD", "model"],
            ["robotics", "servo", "actuator", "coding", "chassis", "motion", "Arduino"],
            ["wearables", "smartwatch", "tracker", "fitness", "biometric", "heart-rate", "GPS"],
            ["networking", "router", "firewall", "VPN", "switches", "latency", "packets"],
            ["audio", "speakers", "amplifier", "headphones", "DAC", "vinyl", "acoustic"],
            ["solar", "renewable", "battery", "inverter", "panels", "energy", "grid"],
            ["VR-headset", "virtual-reality", "augmented", "metaverse", "haptic", "immersive", "spatial"],
            ["coding", "Python", "JavaScript", "hackathon", "github", "devops", "linux"],
        ],
    },
    "SPORTS_AND_FITNESS": {
        "nouns": ["Players", "Athletes", "Fans", "Clubs", "Teams", "League",
                  "Warriors", "Runners", "Riders", "Surfers", "Climbers"],
        "adjectives": ["Pro", "Amateur", "Youth", "Senior", "Weekend",
                       "Competitive", "Recreational", "Indoor", "Outdoor", "Elite"],
        "keyword_sets": [
            ["cricket", "batting", "bowling", "IPL", "test-match", "wicket", "pitch"],
            ["football", "soccer", "striker", "tactics", "league", "penalty", "goal"],
            ["basketball", "dribble", "three-point", "NBA", "defense", "rebound", "dunk"],
            ["tennis", "serve", "rally", "backhand", "deuce", "grand-slam", "clay"],
            ["badminton", "smash", "shuttle", "net-play", "doubles", "rally", "grip"],
            ["swimming", "freestyle", "backstroke", "flip-turn", "pool", "lap", "timing"],
            ["cycling", "sprinting", "peloton", "climbing", "road-race", "velodrome", "watts"],
            ["volleyball", "spike", "serve", "block", "set", "dig", "libero"],
            ["hockey", "stick", "puck", "slap-shot", "goalie", "assist", "rink"],
            ["golf", "swing", "fairway", "putting", "birdie", "handicap", "caddy"],
            ["martial-arts", "sparring", "kata", "belt", "dojo", "judo", "kickbox"],
            ["climbing", "bouldering", "top-rope", "crimp", "hold", "overhang", "dyno"],
            ["surfing", "waves", "paddling", "longboard", "wipeout", "barrel", "tide"],
            ["skiing", "snowboard", "powder", "slalom", "moguls", "piste", "chairlift"],
            ["marathon", "training", "pace", "interval", "threshold", "mileage", "taper"],
        ],
    },
    "BOOKS_AND_STATIONERY": {
        "nouns": ["Readers", "Writers", "Authors", "Scholars", "Bookworms",
                  "Bibliophiles", "Critics", "Poets", "Storytellers", "Editors"],
        "adjectives": ["Literary", "Classic", "Modern", "Academic", "Creative",
                       "Children", "Young-Adult", "Regional", "Multilingual", "Digital"],
        "keyword_sets": [
            ["fiction", "novel", "narrative", "plot", "character", "prose", "story"],
            ["poetry", "verse", "rhyme", "stanza", "metaphor", "lyric", "haiku"],
            ["non-fiction", "memoir", "biography", "history", "science", "essay", "facts"],
            ["mystery", "thriller", "suspense", "detective", "clues", "whodunit", "plot-twist"],
            ["fantasy", "magic", "world-build", "dragons", "quest", "wizard", "realms"],
            ["sci-fi", "space", "dystopia", "robots", "future", "aliens", "time-travel"],
            ["self-help", "mindset", "habits", "growth", "coaching", "success", "goals"],
            ["children", "picture-book", "fairy-tale", "moral", "illustrated", "bedtime", "rhyme"],
            ["comics", "manga", "graphic", "panels", "inker", "colorist", "superhero"],
            ["stationery", "journal", "planner", "fountain-pen", "washi-tape", "calligraphy", "ink"],
            ["book-club", "reading-list", "discussion", "critique", "review", "annotation", "notes"],
            ["history", "ancient", "medieval", "war", "empire", "revolution", "archive"],
            ["philosophy", "ethics", "logic", "existential", "Stoic", "reason", "wisdom"],
        ],
    },
    "HOME_AND_KITCHEN_ESSENTIALS": {
        "nouns": ["Decorators", "Designers", "Homemakers", "Renovators",
                  "Organizers", "Dwellers", "Builders", "Stylists"],
        "adjectives": ["Modern", "Traditional", "Minimal", "Boho", "Smart",
                       "Sustainable", "Tiny", "Luxury", "Urban", "Rustic"],
        "keyword_sets": [
            ["interior", "decor", "furniture", "minimalist", "aesthetic", "cozy", "design"],
            ["kitchen", "cooking", "storage", "organizer", "cabinet", "pantry", "prep"],
            ["smart-home", "automation", "lighting", "security", "thermostat", "sensors", "energy"],
            ["DIY-home", "renovation", "paint", "walls", "tiling", "flooring", "tools"],
            ["plants", "indoor", "potting", "watering", "succulents", "air-purify", "greenery"],
            ["tiny-house", "minimalism", "off-grid", "compact", "downsizing", "mobile", "van"],
            ["storage", "declutter", "konmari", "boxes", "shelving", "organize", "space"],
            ["Vastu", "Feng-Shui", "energy", "direction", "placement", "harmony", "balance"],
            ["sustainable", "recycled", "bamboo", "eco-home", "zero-waste", "natural", "compost"],
            ["lighting", "ambiance", "lamps", "bulbs", "dimmers", "spotlight", "neon"],
        ],
    },
    "ELECTRONICS_AND_GADGETS": {
        "nouns": ["Makers", "Hackers", "Builders", "Coders", "Engineers",
                  "Geeks", "Techies", "Innovators", "Tinkerers", "Hobbyists"],
        "adjectives": ["Digital", "Smart", "Open-Source", "DIY", "Wireless",
                       "Mobile", "Embedded", "Cloud", "Robotics", "Gaming"],
        "keyword_sets": [
            ["arduino", "raspberry-pi", "IoT", "sensors", "open-source", "maker", "proto"],
            ["gaming", "esports", "console", "streaming", "controller", "monitor", "fps"],
            ["photography", "mirrorless", "camera", "lens", "editing", "raw", "tripod"],
            ["drone", "fpv-racing", "aerial-photo", "DJI-drone", "payload", "hovering", "film"],
            ["smart-home", "automation", "Alexa", "HomeKit", "lights", "thermostat", "hub"],
        ],
    },
    "SPORTS_AND_FITNESS": {
        "nouns": ["Players", "Athletes", "Fans", "Clubs", "Teams", "League",
                  "Warriors", "Runners", "Riders", "Surfers", "Climbers"],
        "adjectives": ["Pro", "Amateur", "Youth", "Senior", "Weekend",
                       "Competitive", "Recreational", "Indoor", "Outdoor", "Elite"],
        "keyword_sets": [
            ["cricket", "batting", "bowling", "IPL", "test-match", "wicket", "pitch"],
            ["football", "soccer", "striker", "tactics", "league", "penalty", "goal"],
            ["basketball", "dribble", "three-point", "NBA", "defense", "rebound", "dunk"],
            ["tennis", "serve", "rally", "backhand", "deuce", "grand-slam", "clay"],
            ["cycling", "sprinting", "peloton", "climbing", "road-race", "velodrome", "watts"],
        ],
    },
    "ORGANIC_AND_NATURAL_PRODUCTS": {
        "nouns": ["Farmers", "Growers", "Producers", "Harvesters",
                  "Foragers", "Cultivators", "Gardeners", "Artisans"],
        "adjectives": ["Certified", "Wild", "Heritage", "Biodynamic", "Chemical-Free",
                       "Sustainable", "Native", "Heirloom", "Raw", "Unprocessed"],
        "keyword_sets": [
            ["organic", "certified", "no-pesticide", "natural", "chemical-free", "clean", "healthy"],
            ["herbs", "spices", "medicinal", "aromatic", "dried", "fresh", "harvest"],
            ["honey", "raw-honey", "beeswax", "pollinator", "apiary", "natural", "pure"],
            ["coffee", "single-origin", "estate", "shade-grown", "arabica", "fair-trade", "roast"],
            ["tea", "orthodox", "first-flush", "garden", "estate", "loose-leaf", "green"],
            ["oils", "cold-pressed", "extra-virgin", "coconut-oil", "sesame", "hemp", "pure"],
            ["grains", "millets", "quinoa", "amaranth", "whole-grain", "heirloom", "ancient"],
            ["fruits", "tropical", "seasonal", "sun-dried", "preserved", "organic", "orchard"],
            ["seeds", "chia", "flaxseed", "sunflower", "pumpkin", "sprouting", "raw"],
            ["superfoods", "moringa", "turmeric", "ashwagandha", "spirulina", "maca", "ginger"],
        ],
    },
    "ART_AND_CRAFTS": {
        "nouns": ["Artists", "Artisans", "Painters", "Sculptors", "Crafters",
                  "Potters", "Weavers", "Printmakers", "Illustrators", "Muralists"],
        "adjectives": ["Folk", "Contemporary", "Traditional", "Street", "Digital",
                       "Abstract", "Tribal", "Modern", "Experimental", "Urban"],
        "keyword_sets": [
            ["painting", "canvas", "acrylic", "oil-paint", "brush", "palette", "studio"],
            ["pottery", "ceramics", "wheel", "kiln", "glazing", "clay", "stoneware"],
            ["block-print", "natural-dye", "cotton", "woodblock", "resist", "fabric", "artisan"],
            ["sculpture", "clay", "marble", "carving", "casting", "bronze", "installation"],
            ["folk-art", "tribal", "traditional", "rural", "indigenous", "heritage", "pattern"],
            ["digital-art", "illustration", "vector", "tablet", "procreate", "design", "pixel"],
            ["calligraphy", "lettering", "ink", "nib", "brush-pen", "script", "typography"],
            ["textile", "weaving", "embroidery", "dyeing", "looming", "fiber", "thread"],
            ["mosaic", "stained-glass", "tiles", "grout", "color", "pattern", "installation"],
            ["photography", "darkroom", "film", "composition", "portrait", "street", "exposure"],
        ],
    },
    "MUSIC_AND_ENTERTAINMENT": {
        "nouns": ["Musicians", "Artists", "Performers", "Fans", "Collectors",
                  "Producers", "Singers", "Composers", "Dancers", "Enthusiasts"],
        "adjectives": ["Classical", "Indie", "Folk", "Electronic", "Jazz",
                       "Hip-Hop", "Rock", "Fusion", "Acoustic", "Live"],
        "keyword_sets": [
            ["classical", "symphony", "orchestra", "sonata", "concerto", "strings", "recital"],
            ["jazz", "improv", "blues", "saxophone", "trumpet", "swing", "bebop"],
            ["rock", "guitar", "distortion", "riff", "band", "stage", "venue"],
            ["hip-hop", "rap", "beats", "freestyle", "verse", "bars", "producer"],
            ["folk", "acoustic", "storytelling", "ballad", "roots", "traditional", "strings"],
            ["electronic", "synth", "disc-jockey", "techno", "ambient", "rave", "waveform"],
            ["carnatic", "mridangam", "veena", "raaga", "thalam", "sabha", "vocal"],
            ["hindustani", "sitar", "tabla", "raag", "thumri", "khayal", "riyaz"],
            ["film-music", "soundtrack", "score", "playback", "composer", "orchestra", "BGM"],
            ["dance", "choreography", "rhythm", "stage", "recital", "troupe", "moves"],
            ["podcast", "audio", "hosting", "recording", "editing", "narration", "episodes"],
        ],
    },
    "PET_SUPPLIES": {
        "nouns": ["Owners", "Lovers", "Rescuers", "Breeders", "Trainers",
                  "Hobbyists", "Keepers", "Carers", "Adopters"],
        "adjectives": ["Rescue", "Certified", "Urban", "Senior", "Exotic",
                       "Healthy", "Happy", "Pedigree", "Adopted", "Wild"],
        "keyword_sets": [
            ["dogs", "training", "adoption", "rescue", "grooming", "vet", "breed"],
            ["cats", "feline", "indoor-cat", "adoption", "grooming", "litter", "meow"],
            ["birds", "parrots", "aviary", "feeder", "chirping", "birdwatching", "seeds"],
            ["aquarium", "fish", "planted-tank", "reef", "freshwater", "marine", "filter"],
            ["reptiles", "gecko", "terrarium", "lizard", "snake", "basking", "habitat"],
            ["small-pets", "rabbit", "hamster", "guinea-pig", "cage", "bedding", "pellets"],
            ["nutrition", "pet-food", "raw-diet", "kibble", "treats", "supplements", "vets"],
            ["grooming", "bathing", "trimming", "nails", "brush", "shampoo", "spa"],
        ],
    },
    "GARDENING_AND_OUTDOOR": {
        "nouns": ["Gardeners", "Growers", "Farmers", "Planters", "Harvesters",
                  "Naturalists", "Foragers", "Homesteaders", "Explorers"],
        "adjectives": ["Urban", "Terrace", "Organic", "Indoor", "Water",
                       "Heritage", "Permaculture", "Rooftop", "Community", "Wild"],
        "keyword_sets": [
            ["terrace-garden", "balcony", "containers", "pots", "urban-farm", "compact", "soil"],
            ["permaculture", "food-forest", "guild", "water", "companion", "mulch", "zones"],
            ["composting", "worms", "vermi", "organic-waste", "humus", "bins", "garden"],
            ["seeds", "heirloom", "seed-saving", "germination", "nursery", "sprouting", "rare"],
            ["herbs", "mint", "basil", "rosemary", "thyme", "coriander", "kitchen"],
            ["vegetables", "tomatoes", "beans", "spinach", "peppers", "cucumbers", "greens"],
            ["flowers", "blooms", "pollinator", "rose", "marigold", "jasmine", "fragrant"],
            ["bonsai", "miniature", "pruning", "wiring", "training", "artistic", "zen"],
            ["water-garden", "pond", "lotus", "water-lily", "fish", "aquatic", "feature"],
            ["orchard", "fruit-trees", "grafting", "pruning", "harvest", "seasonal", "apples"],
        ],
    },
    "DIY_AND_HOBBY": {
        "nouns": ["Makers", "Hobbyists", "Crafters", "Builders", "Tinkerers",
                  "Collectors", "Restorers", "Modelers", "Hackers"],
        "adjectives": ["Amateur", "Weekend", "Passionate", "Skilled", "Creative",
                       "Vintage", "Modern", "Advanced", "Beginner", "Community"],
        "keyword_sets": [
            ["woodworking", "joinery", "router", "chisel", "finishing", "oak", "dovetail"],
            ["3d-printing", "FDM-print", "resin", "slicer", "CAD", "filament", "maker"],
            ["electronics", "soldering", "PCB", "circuit", "breadboard", "components", "debug"],
            ["model-making", "scale-model", "kit", "painting", "weathering", "diorama", "glue"],
            ["knitting", "crocheting", "yarn", "needles", "pattern", "wool", "stitch"],
            ["leatherwork", "tanning", "stitching", "tooling", "carving", "wax", "hide"],
            ["glassblowing", "fusing", "mosaic", "stained", "kiln", "cold-work", "color"],
            ["RC-vehicle", "radio-control", "servo", "transmitter", "brushless", "LiPo", "track"],
            ["astronomy", "telescope", "stargazing", "astrophoto", "planets", "nebula", "mount"],
            ["origami", "paper-craft", "folding", "geometry", "modular", "crease", "design"],
            ["candle-making", "wax", "fragrance", "molds", "wicks", "soy-wax", "aromas"],
            ["soap-making", "cold-process", "lye", "oils", "fragrance", "molds", "curing"],
        ],
    },
    "AUTOMOTIVE_AND_ACCESSORIES": {
        "nouns": ["Riders", "Drivers", "Owners", "Enthusiasts", "Collectors",
                  "Mechanics", "Restorers", "Racers", "Customizers"],
        "adjectives": ["Classic", "Modern", "Electric", "Off-Road", "Performance",
                       "Vintage", "Custom", "Track", "Touring", "Urban"],
        "keyword_sets": [
            ["motorcycles", "touring", "cruiser", "trail", "helmet", "exhaust", "throttle"],
            ["classic-car", "restoration", "vintage", "muscle", "bodywork", "chrome", "patina"],
            ["electric-car", "EV-range", "charging", "battery", "regen", "silent", "zero-emission"],
            ["off-road", "SUV", "4x4", "mud", "trail", "winch", "suspension"],
            ["car-detailing", "ceramic-coat", "polishing", "PPF", "wax", "buff", "interior"],
            ["track-day", "circuit", "lap-time", "braking", "cornering", "downforce", "rubber"],
            ["customizing", "modified", "lowered", "wide-body", "wrap", "rims", "camber"],
            ["scooters", "commute", "mileage", "urban", "two-wheeler", "gearless", "traffic"],
            ["autocross", "rallying", "drift", "handbrake", "oversteer", "tire-wear", "cone"],
        ],
    },
    "LOCAL_SPECIALTIES": {
        "nouns": ["Artisans", "Producers", "Traders", "Cultivators", "Makers",
                  "Exporters", "Preservers", "Collectors", "Connoisseurs"],
        "adjectives": ["Heritage", "GI-Tagged", "Traditional", "Handcrafted", "Regional",
                       "Authentic", "Native", "Rare", "Seasonal", "Premium"],
        "keyword_sets": [
            ["handicraft", "GI-tag", "artisan", "handmade", "regional", "export", "heritage"],
            ["silk", "weaving", "loom", "yarn", "woven", "zari", "jacquard"],
            ["spices", "pepper", "cardamom", "saffron", "vanilla", "cinnamon", "export"],
            ["pottery", "terracotta", "clay", "hand-thrown", "local", "traditional", "kiln"],
            ["honey", "forest-honey", "raw", "harvested", "beekeeper", "variety", "pure"],
            ["wine", "grapes", "vineyard", "local-variety", "harvest", "fermented", "estate"],
            ["textiles", "block-print", "batik", "resist-dye", "fabric", "pattern", "cotton"],
            ["jaggery", "sugarcane", "organic", "palm-sugar", "rural", "unrefined", "sweet"],
            ["bamboo", "cane", "basketry", "furniture", "eco-material", "woven", "craft"],
        ],
    },
    "JEWELLERY_AND_ACCESSORIES": {
        "nouns": ["Jewellers", "Artisans", "Collectors", "Traders", "Designers",
                  "Buyers", "Enthusiasts", "Crafters", "Makers"],
        "adjectives": ["Traditional", "Contemporary", "Bridal", "Fashion", "Handcrafted",
                       "Antique", "Silver", "Gold", "Gemstone", "Tribal"],
        "keyword_sets": [
            ["gold", "22-karat", "hallmark", "bridal", "necklace", "earrings", "bangles"],
            ["silver", "sterling", "oxidised", "tribal", "handmade", "artisan", "chunky"],
            ["gemstone", "sapphire", "emerald", "rubies", "certified", "faceted", "setting"],
            ["kundan", "meenakari", "polki", "jadau", "bridal", "filigree", "rajasthani"],
            ["fashion", "imitation", "trendy", "costume", "affordable", "earrings", "layered"],
            ["diamonds", "solitaire", "brilliant-cut", "certified", "grading", "carat", "clarity"],
            ["pearls", "freshwater", "baroque", "strands", "lustre", "nacre", "keshi"],
            ["tribal", "indigenous", "beaded", "copper", "brass", "ethnic", "ritual"],
        ],
    },
    "BEAUTY_AND_PERSONAL_CARE": {
        "nouns": ["Enthusiasts", "Practitioners", "Therapists", "Artists",
                  "Influencers", "Experts", "Community", "Professionals"],
        "adjectives": ["Natural", "Organic", "Clean", "Luxury", "DIY",
                       "Ayurvedic", "Korean", "Vegan", "Minimalist", "Professional"],
        "keyword_sets": [
            ["skincare", "routine", "serum", "moisturizer", "SPF", "toner", "cleanser"],
            ["natural-beauty", "organic", "aloe-vera", "turmeric", "rose-water", "diy-mask", "clean"],
            ["haircare", "shampoo", "conditioner", "scalp", "oil-treatment", "mask", "curl"],
            ["makeup", "foundation", "contouring", "eyeshadow", "lipstick", "blending", "brushes"],
            ["fragrance", "perfume", "oud", "niche", "scent", "layering", "notes"],
            ["k-beauty", "glass-skin", "snail-cream", "essence", "sheet-mask", "routine", "glow"],
            ["ayurvedic", "neem", "amla", "brahmi", "shikakai", "coconut-oil", "herbal"],
            ["nail-art", "gel-nails", "acrylic", "stamping", "nail-polish", "designs", "cuticle"],
            ["spa", "massage", "facial", "body-scrub", "steaming", "relaxation", "wellness"],
        ],
    },
    "TOYS_GAMES_AND_BABY_PRODUCTS": {
        "nouns": ["Parents", "Collectors", "Gamers", "Children", "Educators",
                  "Hobbyists", "Enthusiasts", "Players"],
        "adjectives": ["Montessori", "Waldorf", "Educational", "Creative", "STEM",
                       "Outdoor", "Indoor", "Vintage", "Board-Game", "Digital"],
        "keyword_sets": [
            ["board-games", "strategy", "Catan", "Pandemic", "Carcassonne", "dice", "turns"],
            ["LEGO", "building", "sets", "bricks", "Technic", "creator", "custom"],
            ["Montessori", "wooden-toys", "open-ended", "learning", "sensory", "waldorf", "screen-free"],
            ["outdoor-play", "swings", "slides", "sandbox", "bikes", "scooters", "active"],
            ["puzzles", "jigsaw", "brain-teaser", "logic", "memory", "problem-solve", "kids"],
            ["STEM-toys", "coding", "robotics", "experiments", "science-kit", "circuits", "math"],
            ["baby-gear", "stroller", "carrier", "feeding", "teethers", "mobiles", "nursery"],
            ["card-games", "uno", "poker", "trick-taking", "bluffing", "hand-management", "deck"],
            ["role-play", "costumes", "pretend", "kitchen-set", "doctor-kit", "action-figures", "dolls"],
        ],
    },
    "MEDICINAL_AND_HERBAL_PRODUCTS": {
        "nouns": ["Practitioners", "Farmers", "Researchers", "Healers",
                  "Herbalists", "Advocates", "Growers", "Distributors"],
        "adjectives": ["Certified", "Traditional", "Holistic", "Organic", "Wild-Crafted",
                       "Clinical", "Naturopathic", "Ayurvedic", "Homeopathic", "Integrative"],
        "keyword_sets": [
            ["ayurveda", "neem", "turmeric", "ashwagandha", "triphala", "herbal", "vaidya"],
            ["homeopathy", "remedy", "dilution", "miasm", "constitutional", "potency", "healing"],
            ["herbs", "adaptogens", "elderberry", "echinacea", "valerian", "chamomile", "tincture"],
            ["medicinal-plants", "wild-crafted", "forest", "harvesting", "drying", "extraction", "pure"],
            ["naturopathy", "detox", "fasting", "hydrotherapy", "massage", "nutrition", "holistic"],
            ["TCM", "acupuncture", "meridian", "cupping", "herbal-formula", "pulse", "yin-yang"],
            ["essential-oils", "aromatherapy", "diffuser", "topical", "inhalation", "pure", "blends"],
        ],
    },
}

# ── Suffix pool ───────────────────────────────────────────────────────────────
SUFFIXES = [
    "Community", "Circle", "Club", "Network", "Collective", "Society",
    "Guild", "Hub", "Forum", "Group", "Association", "Alliance",
    "Brotherhood", "Federation", "Union", "Tribe", "Squad", "Crew",
    "League", "Chapter", "Council", "Movement", "Enthusiasts", "Lovers",
]

# ── HTTP helper ───────────────────────────────────────────────────────────────
def post_community(payload):
    body = json.dumps(payload).encode()
    req = urllib.request.Request(
        BASE_URL, data=body,
        headers={"Content-Type": "application/json", "Authorization": f"Basic {AUTH}"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return True, "OK"
    except urllib.error.HTTPError as e:
        body_text = e.read().decode()
        if e.code == 409:
            return True, "SKIP"
        return False, f"HTTP {e.code}: {body_text[:150]}"
    except Exception as ex:
        return False, str(ex)[:100]

# ── Generator ─────────────────────────────────────────────────────────────────
def generate_communities(target):
    seen_names = set()
    communities = []
    category_list = list(CATEGORIES.keys())

    random.seed(42)
    attempts = 0

    while len(communities) < target and attempts < target * 20:
        attempts += 1
        category = random.choice(category_list)
        data = CATEGORIES[category]
        location = random.choice(LOCATIONS)
        city = location.split(",")[0].strip()

        adj = random.choice(data["adjectives"])
        noun = random.choice(data["nouns"])
        suffix = random.choice(SUFFIXES)

        name = f"{city} {adj} {noun} {suffix}"
        # Deduplicate
        if name in seen_names:
            # Try without adjective
            name = f"{city} {noun} {suffix}"
        if name in seen_names:
            continue
        seen_names.add(name)

        c_type = pick_type(location)
        keywords = list(random.choice(data["keyword_sets"]))
        random.shuffle(keywords)

        # Replace last keyword with a city-slug so every set is unique
        city_slug = city.lower().replace(" ", "-")[:17]
        keywords[-1] = city_slug

        communities.append((name, c_type, category, location, keywords))

    return communities

# ── Main ──────────────────────────────────────────────────────────────────────
def main():
    print(f"Generating {TARGET} communities...")
    communities = generate_communities(TARGET)
    print(f"Generated {len(communities)} unique communities. Seeding to {BASE_URL}\n")

    ok_count = fail_count = skip_count = 0

    for i, (name, c_type, interest, location, keywords) in enumerate(communities, 1):
        uid = f"COM-{c_type[:3]}-{i:05d}"
        payload = {
            "communityName": name,
            "communityUid": uid,
            "type": c_type,
            "interestCategory": interest,
            "location": location,
            "keywords": keywords[:7],
            "customerId": str(uuid.uuid4()),
        }

        success, resp = post_community(payload)
        if resp == "SKIP":
            skip_count += 1
            status = "~"
        elif success:
            ok_count += 1
            status = "✓"
        else:
            fail_count += 1
            status = "✗"

        if i % 100 == 0 or not success:
            print(f"[{i:>5}/{len(communities)}] {status}  {name[:60]:<60}  {location}")
            if not success:
                print(f"         └─ {resp}")

        time.sleep(0.05)

    print(f"\n{'─'*70}")
    print(f"Done: {ok_count} inserted, {skip_count} skipped (already exist), {fail_count} failed")

if __name__ == "__main__":
    main()
