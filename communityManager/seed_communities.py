#!/usr/bin/env python3
"""
Seed script — inserts 250 meaningful communities via POST /v1/api/communities/createCommunity
Run after CommunityManager service is up:  python3 seed_communities.py
"""

import json, uuid, time, sys, base64
import urllib.request, urllib.error

BASE_URL = "http://localhost:8081/v1/api/communities/createCommunity"
AUTH = base64.b64encode(b"admin:admin123").decode()

# ── Enum values from the service ──────────────────────────────────────────────

COMMUNITY_TYPES = [
    "LINGUISTIC", "RELIGIOUS", "ETHNIC", "REGIONAL", "SOCIO_CULTURAL", "GEOGRAPHICAL"
]

INTEREST_CATEGORIES = [
    "FOOD_AND_BEVERAGES", "FASHION_AND_LIFESTYLE", "HEALTH_AND_WELLNESS",
    "BEAUTY_AND_PERSONAL_CARE", "JEWELLERY_AND_ACCESSORIES", "TOYS_GAMES_AND_BABY_PRODUCTS",
    "BOOKS_AND_STATIONERY", "HOME_AND_KITCHEN_ESSENTIALS", "ELECTRONICS_AND_GADGETS",
    "SPORTS_AND_FITNESS", "MEDICINAL_AND_HERBAL_PRODUCTS", "ORGANIC_AND_NATURAL_PRODUCTS",
    "ART_AND_CRAFTS", "MUSIC_AND_ENTERTAINMENT", "PET_SUPPLIES", "GARDENING_AND_OUTDOOR",
    "DIY_AND_HOBBY", "AUTOMOTIVE_AND_ACCESSORIES", "LOCAL_SPECIALTIES",
]

# ── Meaningful community definitions ──────────────────────────────────────────
# Format: (name, type, interestCategory, location, keywords[max 7])

COMMUNITIES = [
    # ── Food & Beverages ──────────────────────────────────────────────────────
    ("Austin Organic Foodies", "REGIONAL", "FOOD_AND_BEVERAGES", "Austin, TX",
     ["organic", "local-farm", "vegan", "farmers-market", "healthy", "gluten-free", "seasonal"]),
    ("Tamil Nadu Spice Lovers", "ETHNIC", "FOOD_AND_BEVERAGES", "Chennai, India",
     ["spices", "south-indian", "chettinad", "filter-coffee", "idli", "rasam", "tamarind"]),
    ("Brooklyn Craft Beer Club", "GEOGRAPHICAL", "FOOD_AND_BEVERAGES", "Brooklyn, NY",
     ["craft-beer", "microbrewery", "hops", "IPA", "stout", "ale", "tasting"]),
    ("Punjabi Dhaba Collective", "ETHNIC", "FOOD_AND_BEVERAGES", "Amritsar, India",
     ["punjabi", "butter-chicken", "lassi", "paratha", "makki-roti", "sarson-saag", "dhaba"]),
    ("Seattle Vegan Kitchen", "SOCIO_CULTURAL", "FOOD_AND_BEVERAGES", "Seattle, WA",
     ["vegan", "plant-based", "cruelty-free", "whole-foods", "detox", "smoothies", "tofu"]),
    ("Mumbai Street Food Enthusiasts", "GEOGRAPHICAL", "FOOD_AND_BEVERAGES", "Mumbai, India",
     ["vada-pav", "pav-bhaji", "bhelpuri", "streetfood", "chaat", "dabba", "monsoon"]),
    ("Italian Heritage Kitchen", "ETHNIC", "FOOD_AND_BEVERAGES", "New York, NY",
     ["pasta", "risotto", "tiramisu", "espresso", "olive-oil", "pizza", "gelato"]),
    ("Hyderabad Biryani Brotherhood", "REGIONAL", "FOOD_AND_BEVERAGES", "Hyderabad, India",
     ["biryani", "haleem", "dum", "basmati", "saffron", "kachchi", "mirchi"]),
    ("San Francisco Farmers Market Circle", "GEOGRAPHICAL", "FOOD_AND_BEVERAGES", "San Francisco, CA",
     ["farmers-market", "seasonal", "heirloom", "artisan", "honey", "sourdough", "fresh"]),
    ("Korean BBQ Community", "ETHNIC", "FOOD_AND_BEVERAGES", "Los Angeles, CA",
     ["korean-bbq", "galbi", "bulgogi", "kimchi", "soju", "banchan", "grilling"]),
    ("Gujarat Jain Food Circle", "RELIGIOUS", "FOOD_AND_BEVERAGES", "Ahmedabad, India",
     ["jain", "satvik", "no-onion", "no-garlic", "fasting", "paryushan", "dhokla"]),
    ("New Orleans Creole Collective", "REGIONAL", "FOOD_AND_BEVERAGES", "New Orleans, LA",
     ["creole", "cajun", "gumbo", "jambalaya", "beignets", "po-boy", "roux"]),
    ("Tokyo Ramen Lovers", "LINGUISTIC", "FOOD_AND_BEVERAGES", "Tokyo, Japan",
     ["ramen", "tonkotsu", "soy-sauce", "miso", "noodles", "chashu", "umami"]),
    ("Kerala Ayurvedic Food Community", "REGIONAL", "FOOD_AND_BEVERAGES", "Thiruvananthapuram, India",
     ["ayurveda", "coconut", "curry-leaf", "turmeric", "sadhya", "kanji", "medicinal"]),
    ("Chicago Deep Dish Devotees", "GEOGRAPHICAL", "FOOD_AND_BEVERAGES", "Chicago, IL",
     ["deep-dish", "pizza", "chicago-style", "cheese", "tomato-sauce", "sausage", "italian"]),

    # ── Health & Wellness ─────────────────────────────────────────────────────
    ("Denver Yoga & Mindfulness Circle", "SOCIO_CULTURAL", "HEALTH_AND_WELLNESS", "Denver, CO",
     ["yoga", "mindfulness", "meditation", "breathwork", "wellness", "holistic", "studio"]),
    ("Bangalore Marathon Runners", "GEOGRAPHICAL", "HEALTH_AND_WELLNESS", "Bangalore, India",
     ["running", "marathon", "5km-race", "triathlon", "endurance", "training", "fitness"]),
    ("NYC Functional Fitness Tribe", "GEOGRAPHICAL", "HEALTH_AND_WELLNESS", "New York, NY",
     ["crossfit", "functional", "HIIT", "strength", "conditioning", "weightlifting", "gym"]),
    ("Ayurveda Practitioners Network", "REGIONAL", "HEALTH_AND_WELLNESS", "Pune, India",
     ["ayurveda", "panchakarma", "herbs", "dosha", "cleanse", "prakruti", "holistic"]),
    ("Silicon Valley Sleep Wellness Group", "SOCIO_CULTURAL", "HEALTH_AND_WELLNESS", "San Jose, CA",
     ["sleep", "recovery", "biohacking", "circadian", "naps", "wellness", "stress"]),
    ("Mumbai Pilates & Stretching Hub", "GEOGRAPHICAL", "HEALTH_AND_WELLNESS", "Mumbai, India",
     ["pilates", "flexibility", "posture", "core", "stretching", "reformer", "balance"]),
    ("Austin Mental Health Support Circle", "REGIONAL", "HEALTH_AND_WELLNESS", "Austin, TX",
     ["mental-health", "therapy", "anxiety", "support", "mindfulness", "CBT", "journaling"]),
    ("Portland Cycling & Commuter Fitness", "GEOGRAPHICAL", "HEALTH_AND_WELLNESS", "Portland, OR",
     ["cycling", "commuter", "e-bike", "road-bike", "trail", "cardio", "eco-friendly"]),

    # ── Fashion & Lifestyle ───────────────────────────────────────────────────
    ("Delhi Designer Wear Collective", "REGIONAL", "FASHION_AND_LIFESTYLE", "New Delhi, India",
     ["designer", "ethnic", "lehenga", "saree", "fusion", "handloom", "boutique"]),
    ("LA Streetwear Scene", "GEOGRAPHICAL", "FASHION_AND_LIFESTYLE", "Los Angeles, CA",
     ["streetwear", "sneakers", "hypebeast", "limited-edition", "graphic-tee", "hoodie", "drops"]),
    ("Paris Vintage Fashion Circle", "LINGUISTIC", "FASHION_AND_LIFESTYLE", "Paris, France",
     ["vintage", "thrift", "secondhand", "couture", "retro", "upcycle", "sustainable"]),
    ("Kolkata Handloom Weavers Guild", "ETHNIC", "FASHION_AND_LIFESTYLE", "Kolkata, India",
     ["handloom", "muslin", "tant", "kantha", "jamdani", "weaving", "artisan"]),
    ("Tokyo Harajuku Style Club", "LINGUISTIC", "FASHION_AND_LIFESTYLE", "Tokyo, Japan",
     ["harajuku", "kawaii", "j-fashion", "cosplay", "lolita", "streetstyle", "anime"]),
    ("NYC Sustainable Fashion Movement", "GEOGRAPHICAL", "FASHION_AND_LIFESTYLE", "New York, NY",
     ["sustainable", "eco-fashion", "slow-fashion", "organic-cotton", "fair-trade", "circular", "ethics"]),
    ("Rajasthani Bandhani Artisans", "REGIONAL", "FASHION_AND_LIFESTYLE", "Jaipur, India",
     ["bandhani", "tie-dye", "block-print", "gota-patti", "leheriya", "mirror-work", "rajasthani"]),

    # ── Electronics & Gadgets ─────────────────────────────────────────────────
    ("Bay Area Makers & Hackers", "GEOGRAPHICAL", "ELECTRONICS_AND_GADGETS", "San Francisco, CA",
     ["maker", "arduino", "raspberry-pi", "IoT", "3d-printing", "hackathon", "open-source"]),
    ("Bangalore Tech Enthusiasts", "GEOGRAPHICAL", "ELECTRONICS_AND_GADGETS", "Bangalore, India",
     ["gadgets", "startups", "deep-learning", "cloud", "drones", "wearables", "smart-home"]),
    ("Seoul Gaming Gear Community", "REGIONAL", "ELECTRONICS_AND_GADGETS", "Seoul, South Korea",
     ["gaming", "esports", "mech-keyboard", "graphics-card", "peripherals", "streaming", "backlit"]),
    ("NYC Photography & Camera Club", "GEOGRAPHICAL", "ELECTRONICS_AND_GADGETS", "New York, NY",
     ["photography", "mirrorless", "camera", "lens", "lightroom", "street-photo", "gear"]),
    ("Austin Home Automation Enthusiasts", "REGIONAL", "ELECTRONICS_AND_GADGETS", "Austin, TX",
     ["smart-home", "Alexa", "HomeKit", "automation", "sensors", "energy-saving", "IoT"]),
    ("London Amateur Radio Operators", "GEOGRAPHICAL", "ELECTRONICS_AND_GADGETS", "London, UK",
     ["amateur-radio", "ham-radio", "shortwave", "antenna", "morse-code", "software-radio", "frequency"]),
    ("Mumbai Drone Pilots Association", "GEOGRAPHICAL", "ELECTRONICS_AND_GADGETS", "Mumbai, India",
     ["drone", "unmanned-aerial", "fpv-racing", "aerial-photo", "DJI-drone", "racing", "cinematography"]),

    # ── Sports & Fitness ──────────────────────────────────────────────────────
    ("Chennai Cricket Fanatics", "REGIONAL", "SPORTS_AND_FITNESS", "Chennai, India",
     ["cricket", "IPL", "CSK", "batting", "bowling", "test-match", "stadium"]),
    ("Miami Beach Volleyball Circuit", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Miami, FL",
     ["volleyball", "beach", "sand", "tournament", "spike", "serve", "outdoor"]),
    ("Delhi Football Academy Parents", "REGIONAL", "SPORTS_AND_FITNESS", "New Delhi, India",
     ["football", "soccer", "youth", "academy", "training", "ISL", "grassroots"]),
    ("Boston Marathon Training Group", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Boston, MA",
     ["marathon", "Boston", "training", "long-run", "tempo", "half-marathon", "charity"]),
    ("Kolkata Football Ultras", "REGIONAL", "SPORTS_AND_FITNESS", "Kolkata, India",
     ["mohun-bagan", "east-bengal", "derby", "football", "ISL", "ultras", "tifo"]),
    ("Austin Rock Climbing Collective", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Austin, TX",
     ["climbing", "bouldering", "top-rope", "lead", "outdoor", "gym", "crag"]),
    ("Singapore Swimming & Aquatics Club", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Singapore",
     ["swimming", "open-water", "triathlon", "butterfly", "relay", "swim-meet", "coaching"]),
    ("Vancouver Ice Hockey Community", "REGIONAL", "SPORTS_AND_FITNESS", "Vancouver, Canada",
     ["hockey", "NHL", "Canucks", "skating", "ice", "puck", "stick"]),

    # ── Books & Stationery ────────────────────────────────────────────────────
    ("Bangalore Literary Society", "GEOGRAPHICAL", "BOOKS_AND_STATIONERY", "Bangalore, India",
     ["literature", "book-club", "fiction", "poetry", "author", "reading", "classics"]),
    ("New York Crime Fiction Readers", "GEOGRAPHICAL", "BOOKS_AND_STATIONERY", "New York, NY",
     ["crime", "thriller", "mystery", "noir", "detective", "whodunit", "suspense"]),
    ("London Children's Book Circle", "GEOGRAPHICAL", "BOOKS_AND_STATIONERY", "London, UK",
     ["children", "picture-book", "illustrated", "Roald-Dahl", "fairy-tale", "education", "bedtime"]),
    ("Delhi Hindi Sahitya Parishad", "LINGUISTIC", "BOOKS_AND_STATIONERY", "New Delhi, India",
     ["hindi", "sahitya", "kavita", "premchand", "munshi", "upanyas", "kavitapath"]),
    ("Science Fiction & Fantasy Club", "SOCIO_CULTURAL", "BOOKS_AND_STATIONERY", "Austin, TX",
     ["sci-fi", "fantasy", "Tolkien", "Asimov", "world-building", "dragons", "space-opera"]),
    ("Manga & Graphic Novel Community", "LINGUISTIC", "BOOKS_AND_STATIONERY", "San Francisco, CA",
     ["manga", "anime", "graphic-novel", "one-piece", "naruto", "shounen", "seinen"]),
    ("MBA Case Study Reading Group", "SOCIO_CULTURAL", "BOOKS_AND_STATIONERY", "Chicago, IL",
     ["business", "case-study", "strategy", "MBA", "leadership", "HBR", "management"]),

    # ── Home & Kitchen ────────────────────────────────────────────────────────
    ("Mumbai Interior Design Community", "GEOGRAPHICAL", "HOME_AND_KITCHEN_ESSENTIALS", "Mumbai, India",
     ["interior", "design", "decor", "minimalist", "furniture", "renovation", "Vastu"]),
    ("Austin Tiny House Movement", "REGIONAL", "HOME_AND_KITCHEN_ESSENTIALS", "Austin, TX",
     ["tiny-house", "minimalism", "off-grid", "sustainable", "DIY", "downsizing", "camper"]),
    ("NYC Apartment Living Hacks", "GEOGRAPHICAL", "HOME_AND_KITCHEN_ESSENTIALS", "New York, NY",
     ["small-space", "storage", "IKEA", "hacks", "apartment", "vertical", "multi-functional"]),
    ("Delhi Kitchen Gadget Enthusiasts", "REGIONAL", "HOME_AND_KITCHEN_ESSENTIALS", "New Delhi, India",
     ["kitchen", "gadgets", "pressure-cooker", "air-fryer", "mixer", "instant-pot", "modular"]),
    ("Bangalore Smart Home Decorators", "GEOGRAPHICAL", "HOME_AND_KITCHEN_ESSENTIALS", "Bangalore, India",
     ["home-decor", "plants", "boho", "scandi", "lighting", "art", "handmade"]),
    ("Portland Sustainable Living Group", "SOCIO_CULTURAL", "HOME_AND_KITCHEN_ESSENTIALS", "Portland, OR",
     ["sustainable", "zero-waste", "compost", "reusable", "eco", "green", "recycle"]),

    # ── Organic & Natural Products ────────────────────────────────────────────
    ("Coorg Coffee Growers Collective", "REGIONAL", "ORGANIC_AND_NATURAL_PRODUCTS", "Coorg, India",
     ["coffee", "arabica", "robusta", "estate", "single-origin", "coorg", "shade-grown"]),
    ("Kerala Coconut & Spice Farmers", "REGIONAL", "ORGANIC_AND_NATURAL_PRODUCTS", "Kochi, India",
     ["coconut", "spices", "pepper", "cardamom", "organic", "plantation", "farm-to-table"]),
    ("Oregon Lavender & Herb Farm Community", "REGIONAL", "ORGANIC_AND_NATURAL_PRODUCTS", "Eugene, OR",
     ["lavender", "herbs", "essential-oil", "distillation", "aromatherapy", "farm", "organic"]),
    ("Himalayan Honey & Wild Products", "GEOGRAPHICAL", "ORGANIC_AND_NATURAL_PRODUCTS", "Himachal Pradesh, India",
     ["honey", "wild", "himalayan", "beekeeping", "raw", "pollinator", "organic"]),
    ("California Avocado Growers Network", "REGIONAL", "ORGANIC_AND_NATURAL_PRODUCTS", "San Diego, CA",
     ["avocado", "Hass", "organic", "grove", "healthy-fat", "guacamole", "sustainable"]),
    ("Darjeeling Tea Connoisseurs", "REGIONAL", "ORGANIC_AND_NATURAL_PRODUCTS", "Darjeeling, India",
     ["tea", "darjeeling", "first-flush", "second-flush", "muscatel", "oolong", "estate"]),

    # ── Art & Crafts ──────────────────────────────────────────────────────────
    ("Jaipur Block Print Artisans", "REGIONAL", "ART_AND_CRAFTS", "Jaipur, India",
     ["block-print", "bagru", "sanganer", "natural-dye", "cotton", "handmade", "artisan"]),
    ("NYC Pottery & Ceramics Studio", "GEOGRAPHICAL", "ART_AND_CRAFTS", "New York, NY",
     ["pottery", "ceramics", "wheel-throwing", "glazing", "kiln", "stoneware", "handbuilt"]),
    ("Madhubani Painting Collective", "ETHNIC", "ART_AND_CRAFTS", "Mithila, India",
     ["madhubani", "mithila", "folk-art", "painting", "natural-colors", "Bihar", "GI-tag"]),
    ("Warli Art Community", "ETHNIC", "ART_AND_CRAFTS", "Palghar, India",
     ["warli", "tribal", "folk-art", "Maharashtra", "geometric", "ritual", "white-painting"]),
    ("Toronto Watercolour Society", "GEOGRAPHICAL", "ART_AND_CRAFTS", "Toronto, Canada",
     ["watercolour", "painting", "landscape", "plein-air", "brush", "pigment", "exhibition"]),
    ("London Macramé & Fiber Arts Circle", "GEOGRAPHICAL", "ART_AND_CRAFTS", "London, UK",
     ["macramé", "fiber-art", "weaving", "knots", "wall-hanging", "bohemian", "yarn"]),
    ("Channapatna Toy Makers Guild", "REGIONAL", "ART_AND_CRAFTS", "Channapatna, India",
     ["channapatna", "wooden-toys", "lacquerware", "GI-tag", "artisan", "Karnataka", "craft"]),

    # ── Music & Entertainment ─────────────────────────────────────────────────
    ("Chennai Carnatic Music Circle", "REGIONAL", "MUSIC_AND_ENTERTAINMENT", "Chennai, India",
     ["carnatic", "veena", "mridangam", "vocal", "raaga", "thalam", "sabha"]),
    ("Mumbai Indie Music Scene", "GEOGRAPHICAL", "MUSIC_AND_ENTERTAINMENT", "Mumbai, India",
     ["indie", "alternative", "band", "gig", "extended-play", "sound-design", "musician"]),
    ("Nashville Country Music Fans", "REGIONAL", "MUSIC_AND_ENTERTAINMENT", "Nashville, TN",
     ["country", "Nashville", "guitar", "fiddle", "songwriter", "Grand-Ole-Opry", "bluegrass"]),
    ("Hindustani Classical Music Guild", "REGIONAL", "MUSIC_AND_ENTERTAINMENT", "Varanasi, India",
     ["hindustani", "sitar", "tabla", "raag", "thumri", "khayal", "gharana"]),
    ("Berlin Electronic Music Collective", "GEOGRAPHICAL", "MUSIC_AND_ENTERTAINMENT", "Berlin, Germany",
     ["techno", "electronic", "disc-jockey", "Berghain", "ambient", "synthesizer", "rave"]),
    ("New Orleans Jazz Preservation Society", "GEOGRAPHICAL", "MUSIC_AND_ENTERTAINMENT", "New Orleans, LA",
     ["jazz", "blues", "saxophone", "trumpet", "swing", "improvisation", "Bourbon-Street"]),
    ("Bollywood Dance Enthusiasts", "SOCIO_CULTURAL", "MUSIC_AND_ENTERTAINMENT", "Mumbai, India",
     ["bollywood", "dance", "item-number", "choreography", "Bharatanatyam", "fusion", "filmi"]),
    ("K-Pop Fan Community India", "LINGUISTIC", "MUSIC_AND_ENTERTAINMENT", "Bangalore, India",
     ["kpop", "BTS", "BLACKPINK", "idol", "fan-meeting", "Korean", "fandom"]),

    # ── Pet Supplies ──────────────────────────────────────────────────────────
    ("Bangalore Dog Lovers Network", "GEOGRAPHICAL", "PET_SUPPLIES", "Bangalore, India",
     ["dogs", "adoption", "rescue", "Labrador", "Indie", "training", "pet-care"]),
    ("NYC Cat Owners Collective", "GEOGRAPHICAL", "PET_SUPPLIES", "New York, NY",
     ["cats", "feline", "adoption", "indoor-cat", "Persian", "Maine-Coon", "cat-cafe"]),
    ("Mumbai Aquarium & Fish Hobbyists", "GEOGRAPHICAL", "PET_SUPPLIES", "Mumbai, India",
     ["aquarium", "fish", "planted-tank", "cichlid", "guppy", "reef", "freshwater"]),
    ("Delhi Bird Watching Society", "GEOGRAPHICAL", "PET_SUPPLIES", "New Delhi, India",
     ["birds", "parrots", "canary", "birdwatching", "migratory", "aviary", "feeder"]),
    ("Austin Reptile & Exotic Pet Club", "REGIONAL", "PET_SUPPLIES", "Austin, TX",
     ["reptile", "gecko", "bearded-dragon", "snake", "terrarium", "exotic", "herping"]),

    # ── Gardening & Outdoor ───────────────────────────────────────────────────
    ("Pune Terrace Garden Community", "GEOGRAPHICAL", "GARDENING_AND_OUTDOOR", "Pune, India",
     ["terrace-garden", "container", "urban-farming", "herbs", "composting", "balcony", "kitchen-garden"]),
    ("Seattle Urban Homesteaders", "GEOGRAPHICAL", "GARDENING_AND_OUTDOOR", "Seattle, WA",
     ["urban-farming", "chickens", "bees", "permaculture", "canning", "homestead", "self-sufficient"]),
    ("Kerala Paddy Field Farmers Network", "REGIONAL", "GARDENING_AND_OUTDOOR", "Palakkad, India",
     ["paddy", "rice", "wetland", "traditional", "seeds", "irrigation", "harvest"]),
    ("London Allotment Gardeners", "GEOGRAPHICAL", "GARDENING_AND_OUTDOOR", "London, UK",
     ["allotment", "vegetable", "growing", "plot", "seasonal", "dig", "harvest"]),
    ("Coimbatore Flower Farmers Guild", "REGIONAL", "GARDENING_AND_OUTDOOR", "Coimbatore, India",
     ["flowers", "jasmine", "rose", "marigold", "export", "greenhouse", "cultivation"]),
    ("Tokyo Bonsai Enthusiasts", "LINGUISTIC", "GARDENING_AND_OUTDOOR", "Tokyo, Japan",
     ["bonsai", "miniature", "pruning", "zen", "Japanese-maple", "juniper", "wiring"]),

    # ── DIY & Hobby ───────────────────────────────────────────────────────────
    ("NYC Woodworking & Furniture Makers", "GEOGRAPHICAL", "DIY_AND_HOBBY", "New York, NY",
     ["woodworking", "joinery", "furniture", "hand-tools", "router", "finishing", "oak"]),
    ("Bangalore 3D Printing Hobbyists", "GEOGRAPHICAL", "DIY_AND_HOBBY", "Bangalore, India",
     ["3d-printing", "FDM", "resin", "CAD", "Fusion360", "filament", "prototyping"]),
    ("Austin Ham Radio & Electronics", "REGIONAL", "DIY_AND_HOBBY", "Austin, TX",
     ["ham-radio", "soldering", "PCB", "electronics", "breadboard", "oscilloscope", "kit"]),
    ("Mumbai Model Train Collectors", "GEOGRAPHICAL", "DIY_AND_HOBBY", "Mumbai, India",
     ["model-trains", "HO-scale", "N-scale", "diorama", "miniature", "railways", "layout"]),
    ("London Scale Model Builders", "GEOGRAPHICAL", "DIY_AND_HOBBY", "London, UK",
     ["scale-model", "airfix", "painting", "weathering", "Tamiya", "diorama", "aircraft"]),
    ("Chennai RC Car Racing Club", "REGIONAL", "DIY_AND_HOBBY", "Chennai, India",
     ["RC-car", "radio-controlled", "racing", "brushless", "drift", "track", "off-road"]),

    # ── Automotive ────────────────────────────────────────────────────────────
    ("Bangalore Royal Enfield Riders", "GEOGRAPHICAL", "AUTOMOTIVE_AND_ACCESSORIES", "Bangalore, India",
     ["Royal-Enfield", "bullet", "touring", "riders", "Himalayan", "café-racer", "cruiser"]),
    ("LA Classic Car Restoration Club", "GEOGRAPHICAL", "AUTOMOTIVE_AND_ACCESSORIES", "Los Angeles, CA",
     ["classic-car", "restoration", "muscle-car", "vintage", "Mustang", "Camaro", "bodywork"]),
    ("Mumbai Electric Vehicle Owners", "GEOGRAPHICAL", "AUTOMOTIVE_AND_ACCESSORIES", "Mumbai, India",
     ["electric-vehicle", "electric-car", "Tata-Nexon", "charging", "range", "battery", "sustainable"]),
    ("Delhi Bike Customizers Network", "REGIONAL", "AUTOMOTIVE_AND_ACCESSORIES", "New Delhi, India",
     ["bike", "custom", "bobber", "chopper", "exhaust", "alloy", "modification"]),
    ("Chennai Car Detailing Community", "REGIONAL", "AUTOMOTIVE_AND_ACCESSORIES", "Chennai, India",
     ["detailing", "ceramic-coating", "PPF", "polishing", "interior", "wax", "shine"]),
    ("Portland EV Charging Advocates", "GEOGRAPHICAL", "AUTOMOTIVE_AND_ACCESSORIES", "Portland, OR",
     ["electric-vehicle", "charging-station", "Tesla", "grid", "renewable", "commute", "infrastructure"]),

    # ── Local Specialties ─────────────────────────────────────────────────────
    ("Assam Silk & Muga Weavers", "REGIONAL", "LOCAL_SPECIALTIES", "Guwahati, India",
     ["muga", "silk", "Assam", "mekhela-chador", "weaving", "GI-tag", "handloom"]),
    ("Nashik Wine Growers Collective", "REGIONAL", "LOCAL_SPECIALTIES", "Nashik, India",
     ["wine", "grapes", "vineyard", "Nashik", "Sula", "Syrah", "harvest"]),
    ("Jodhpur Handicraft Artisans", "REGIONAL", "LOCAL_SPECIALTIES", "Jodhpur, India",
     ["handicraft", "blue-pottery", "tie-dye", "leather", "Jodhpur", "Rajasthan", "export"]),
    ("Kashmiri Pashmina Weavers Union", "REGIONAL", "LOCAL_SPECIALTIES", "Srinagar, India",
     ["pashmina", "shawl", "kashmir", "kani", "embroidery", "sozni", "GI-tag"]),
    ("Darjeeling Sunrise Trekkers", "GEOGRAPHICAL", "LOCAL_SPECIALTIES", "Darjeeling, India",
     ["trek", "sunrise", "tiger-hill", "Kanchenjunga", "hiking", "mountain", "tea-garden"]),
    ("Mysore Agarbatti & Sandalwood Guild", "REGIONAL", "LOCAL_SPECIALTIES", "Mysore, India",
     ["sandalwood", "agarbatti", "incense", "Mysore", "fragrance", "GI-tag", "Karnataka"]),
    ("Ooty Nilgiri Tea Estate Network", "REGIONAL", "LOCAL_SPECIALTIES", "Ooty, India",
     ["Nilgiri", "tea", "blue-mountain", "estate", "orthodox", "FOP", "plantation"]),

    # ── Jewellery ─────────────────────────────────────────────────────────────
    ("Jaipur Kundan Meenakari Artisans", "REGIONAL", "JEWELLERY_AND_ACCESSORIES", "Jaipur, India",
     ["kundan", "meenakari", "polki", "rajasthani", "bridal", "gemstone", "filigree"]),
    ("NYC Diamond District Traders", "GEOGRAPHICAL", "JEWELLERY_AND_ACCESSORIES", "New York, NY",
     ["diamond", "GIA-certified", "engagement", "loose-stones", "wholesale", "grading", "4Cs"]),
    ("Chennai Gold Jewellery Buyers Club", "REGIONAL", "JEWELLERY_AND_ACCESSORIES", "Chennai, India",
     ["gold", "22k", "temple-jewellery", "kolusu", "necklace", "BIS-hallmark", "bridal"]),
    ("Tibetan Silver Jewellery Collective", "ETHNIC", "JEWELLERY_AND_ACCESSORIES", "Dharamsala, India",
     ["tibetan", "silver", "turquoise", "coral", "prayer-wheel", "handcrafted", "Buddhist"]),
    ("Mumbai Fashion Accessories Traders", "GEOGRAPHICAL", "JEWELLERY_AND_ACCESSORIES", "Mumbai, India",
     ["fashion-jewellery", "imitation", "oxidised", "earrings", "bangles", "wholesale", "trendy"]),

    # ── Beauty & Personal Care ────────────────────────────────────────────────
    ("Bangalore Organic Skincare Circle", "GEOGRAPHICAL", "BEAUTY_AND_PERSONAL_CARE", "Bangalore, India",
     ["skincare", "organic", "aloe-vera", "turmeric", "face-pack", "natural", "cruelty-free"]),
    ("NYC Clean Beauty Community", "GEOGRAPHICAL", "BEAUTY_AND_PERSONAL_CARE", "New York, NY",
     ["clean-beauty", "non-toxic", "paraben-free", "vegan", "serum", "SPF", "glow"]),
    ("Kerala Coconut Oil & Hair Care Guild", "REGIONAL", "BEAUTY_AND_PERSONAL_CARE", "Thrissur, India",
     ["coconut-oil", "hair-care", "ayurvedic", "amla", "brahmi", "shikakai", "scalp"]),
    ("Seoul K-Beauty Enthusiasts", "LINGUISTIC", "BEAUTY_AND_PERSONAL_CARE", "Seoul, South Korea",
     ["k-beauty", "glass-skin", "essence", "sheet-mask", "snail-cream", "routine", "sunscreen"]),
    ("Paris Perfumery & Fragrance Club", "LINGUISTIC", "BEAUTY_AND_PERSONAL_CARE", "Paris, France",
     ["perfume", "niche", "eau-de-parfum", "oud", "jasmine", "nose", "fragrance"]),

    # ── Toys & Baby Products ──────────────────────────────────────────────────
    ("Bangalore Young Parents Circle", "GEOGRAPHICAL", "TOYS_GAMES_AND_BABY_PRODUCTS", "Bangalore, India",
     ["parenting", "newborn", "toddler", "toys", "baby-food", "school", "development"]),
    ("NYC LEGO & Building Blocks Club", "GEOGRAPHICAL", "TOYS_GAMES_AND_BABY_PRODUCTS", "New York, NY",
     ["LEGO", "building", "sets", "MOC", "technic", "creator", "collector"]),
    ("Chennai Board Game Enthusiasts", "GEOGRAPHICAL", "TOYS_GAMES_AND_BABY_PRODUCTS", "Chennai, India",
     ["board-game", "chess", "Catan", "Pandemic", "strategy", "family", "game-night"]),
    ("Pune Montessori Parents Network", "REGIONAL", "TOYS_GAMES_AND_BABY_PRODUCTS", "Pune, India",
     ["Montessori", "wooden-toys", "open-ended", "learning", "sensory", "screen-free", "waldorf"]),

    # ── Medicinal & Herbal ────────────────────────────────────────────────────
    ("Uttarakhand Himalayan Herb Farmers", "REGIONAL", "MEDICINAL_AND_HERBAL_PRODUCTS", "Dehradun, India",
     ["herbs", "himalayan", "ashwagandha", "shilajit", "brahmi", "tulsi", "organic"]),
    ("Kerala Ayurvedic Practitioners Guild", "REGIONAL", "MEDICINAL_AND_HERBAL_PRODUCTS", "Thrissur, India",
     ["ayurveda", "herbal", "neem", "turmeric", "triphala", "panchakarma", "vaidya"]),
    ("Portland Herbal Medicine Community", "GEOGRAPHICAL", "MEDICINAL_AND_HERBAL_PRODUCTS", "Portland, OR",
     ["herbal", "naturopathy", "adaptogens", "elderberry", "echinacea", "tincture", "holistic"]),
    ("Mumbai Homeopathy Practitioners", "GEOGRAPHICAL", "MEDICINAL_AND_HERBAL_PRODUCTS", "Mumbai, India",
     ["homeopathy", "remedy", "constitutional", "Hahnemann", "dilution", "chronic", "natrum"]),

    # ── Religious Communities ─────────────────────────────────────────────────
    ("Tirupati Balaji Devotees Network", "RELIGIOUS", "FOOD_AND_BEVERAGES", "Tirupati, India",
     ["Tirupati", "Balaji", "Venkateswara", "prasad", "laddu", "pilgrimage", "devotees"]),
    ("Amritsar Langar Seva Community", "RELIGIOUS", "FOOD_AND_BEVERAGES", "Amritsar, India",
     ["langar", "sewa", "Sikhism", "Golden-Temple", "vegetarian", "community-kitchen", "seva"]),
    ("Varanasi Ganga Ghats Collective", "RELIGIOUS", "HEALTH_AND_WELLNESS", "Varanasi, India",
     ["Ganga", "ghats", "aarti", "yoga", "pilgrimage", "Shiva", "spirituality"]),
    ("Jerusalem Interfaith Dialogue Group", "RELIGIOUS", "BOOKS_AND_STATIONERY", "Jerusalem, Israel",
     ["interfaith", "dialogue", "peace", "religion", "Torah", "Quran", "Bible"]),
    ("Rishikesh Ashram Seekers", "RELIGIOUS", "HEALTH_AND_WELLNESS", "Rishikesh, India",
     ["ashram", "yoga", "meditation", "Ganga", "spiritual", "retreat", "Vedanta"]),

    # ── Socio-Cultural ────────────────────────────────────────────────────────
    ("Austin Women Entrepreneurs Network", "SOCIO_CULTURAL", "FASHION_AND_LIFESTYLE", "Austin, TX",
     ["women", "entrepreneur", "startup", "networking", "mentorship", "leadership", "business"]),
    ("NYC South Asian Cultural Society", "ETHNIC", "MUSIC_AND_ENTERTAINMENT", "New York, NY",
     ["south-asian", "desi", "Diwali", "Holi", "Bollywood", "culture", "community"]),
    ("San Francisco LGBTQ+ Inclusive Space", "SOCIO_CULTURAL", "HEALTH_AND_WELLNESS", "San Francisco, CA",
     ["LGBTQ", "inclusive", "pride", "safe-space", "community", "mental-health", "advocacy"]),
    ("Toronto Multicultural Food Festival", "SOCIO_CULTURAL", "FOOD_AND_BEVERAGES", "Toronto, Canada",
     ["multicultural", "food-festival", "diverse", "cuisine", "community", "street-food", "culture"]),
    ("Melbourne Aboriginal Art Collective", "ETHNIC", "ART_AND_CRAFTS", "Melbourne, Australia",
     ["aboriginal", "dot-painting", "indigenous", "dreamtime", "ochre", "bark", "australia"]),
    ("Singapore Expat Professionals Club", "SOCIO_CULTURAL", "ELECTRONICS_AND_GADGETS", "Singapore",
     ["expat", "professionals", "networking", "fintech", "startup", "innovation", "APAC"]),

    # ── Geographic communities ────────────────────────────────────────────────
    ("Goa Beach Shack Owners Collective", "GEOGRAPHICAL", "FOOD_AND_BEVERAGES", "Goa, India",
     ["beach-shack", "seafood", "Goa", "tourism", "sunset", "feni", "hospitality"]),
    ("Swiss Alps Winter Sports Community", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Zurich, Switzerland",
     ["skiing", "snowboard", "Alps", "Zermatt", "après-ski", "avalanche", "piste"]),
    ("Rajasthan Desert Safari Community", "GEOGRAPHICAL", "GARDENING_AND_OUTDOOR", "Jaisalmer, India",
     ["desert", "safari", "camel", "dunes", "Thar", "sunset", "Jaisalmer"]),
    ("Ladakh High Altitude Trekkers", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Leh, India",
     ["Ladakh", "trek", "high-altitude", "Pangong", "Nubra", "monastery", "Buddhist"]),
    ("Amazon Basin Eco-Tourism Network", "GEOGRAPHICAL", "GARDENING_AND_OUTDOOR", "Manaus, Brazil",
     ["Amazon", "eco-tourism", "biodiversity", "rainforest", "conservation", "wildlife", "canopy"]),
    ("Tokyo Cherry Blossom Viewing Club", "GEOGRAPHICAL", "GARDENING_AND_OUTDOOR", "Tokyo, Japan",
     ["sakura", "cherry-blossom", "hanami", "spring", "picnic", "Ueno-Park", "pink"]),
    ("Barcelona Architecture Enthusiasts", "GEOGRAPHICAL", "ART_AND_CRAFTS", "Barcelona, Spain",
     ["Gaudi", "architecture", "Sagrada-Familia", "modernisme", "urban", "design", "Catalonia"]),
    ("Cape Town Winelands Explorers", "GEOGRAPHICAL", "LOCAL_SPECIALTIES", "Cape Town, South Africa",
     ["wine", "Stellenbosch", "Pinotage", "vineyard", "Cape-Winelands", "tasting", "harvest"]),
    ("Dubai Luxury Lifestyle Community", "GEOGRAPHICAL", "FASHION_AND_LIFESTYLE", "Dubai, UAE",
     ["luxury", "designer", "Burj-Khalifa", "gold-souk", "supercars", "yacht", "VIP"]),
    ("Sydney Surf & Beach Culture", "GEOGRAPHICAL", "SPORTS_AND_FITNESS", "Sydney, Australia",
     ["surfing", "Bondi", "beach", "waves", "longboard", "lifesaving", "coastal"]),
]

# ── HTTP helper ───────────────────────────────────────────────────────────────

def post_community(payload: dict) -> tuple[bool, str]:
    body = json.dumps(payload).encode()
    req = urllib.request.Request(
        BASE_URL,
        data=body,
        headers={"Content-Type": "application/json", "Authorization": f"Basic {AUTH}"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return True, resp.read().decode()
    except urllib.error.HTTPError as e:
        body = e.read().decode()
        if e.code == 409:
            return True, f"SKIP (already exists)"
        return False, f"HTTP {e.code}: {body[:200]}"
    except Exception as ex:
        return False, str(ex)

# ── Main ──────────────────────────────────────────────────────────────────────

def main():
    print(f"Seeding {len(COMMUNITIES)} communities to {BASE_URL}\n")
    ok_count, fail_count = 0, 0

    for i, (name, c_type, interest, location, keywords) in enumerate(COMMUNITIES, 1):
        uid = f"COM-{c_type[:3]}-{i:04d}"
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
        status = "✓" if success else "✗"
        print(f"[{i:>3}/{len(COMMUNITIES)}] {status}  {name[:55]:<55}  {location}")

        if success:
            ok_count += 1
        else:
            fail_count += 1
            print(f"       └─ {resp[:120]}")

        # Small delay to avoid overwhelming the service
        time.sleep(0.1)

    print(f"\n{'─'*60}")
    print(f"Done: {ok_count} inserted, {fail_count} failed")

if __name__ == "__main__":
    main()
