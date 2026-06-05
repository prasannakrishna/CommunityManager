#!/bin/bash

# ==============================================================================
# Script to create and insert e-commerce search keys into Redis
#
# This script is designed for performance by pipelining Redis commands.
# It simulates an e-commerce marketplace by generating keys based on
# common products, brands, and categories.
#
# Usage:
#   ./create_search_keys.sh [number_of_keys]
#
# Example:
#   ./create_search_keys.sh 1000000
# ==============================================================================

# Redis connection details
REDIS_HOST="localhost"
REDIS_PORT="6379"

# Base words for search key generation (now with spaces)
declare -a PRODUCTS=("laptop" "smartphone" "t-shirt" "headphones" "running shoes" "smart watch" "coffee maker" "blender" "backpack" "gaming keyboard")
declare -a CATEGORIES=("electronics" "apparel" "home" "sports" "accessories" "books" "toys" "beauty" "groceries" "furniture")
declare -a BRANDS=("samsung" "apple" "sony" "nike" "adidas" "logitech" "acer" "bose" "dell" "hp")
declare -a ADJECTIVES=("new" "used" "vintage" "best selling" "premium" "refurbished" "on sale" "limited edition" "high quality" "eco-friendly")
declare -a LOCATIONS=("new york" "california" "tokyo" "london" "paris" "berlin" "sydney" "mumbai" "singapore" "dubai")

# Check if a number of keys argument is provided
if [ -z "$1" ]; then
    echo "Usage: $0 [number_of_keys]"
    exit 1
fi

NUMBER_OF_KEYS=$1

echo "--- Generating and inserting $NUMBER_OF_KEYS keys into Redis ---"
echo "--- Starting Redis Pipelining ---"

# Start the pipeline
# The loop generates keys and pipes them directly to `redis-cli`.
# This is significantly faster than calling `redis-cli` in each iteration.
for ((i=1; i<=NUMBER_OF_KEYS; i++)); do

    # Generate a random combination of words to form a search query
    word1=${PRODUCTS[$((RANDOM % ${#PRODUCTS[@]}))]}
    word2=${BRANDS[$((RANDOM % ${#BRANDS[@]}))]}
    word3=${CATEGORIES[$((RANDOM % ${#CATEGORIES[@]}))]}
    word4=${ADJECTIVES[$((RANDOM % ${#ADJECTIVES[@]}))]}
    word5=${LOCATIONS[$((RANDOM % ${#LOCATIONS[@]}))]}

    # Create a unique key with spaces
    # We use a mix of words to ensure uniqueness and relevance
    search_key="${word1} ${word2} ${word3} ${word4} ${word5}"

    # Truncate the key to a maximum of 17 characters
    truncated_key=${search_key:0:17}

    # Format the command for Redis Sorted Set
    # We use a score of 0, as it's not needed for our use case
    # The key is partitioned by its first character
    redis_key="search:autocomplete:${truncated_key:0:1}"
    echo "ZADD $redis_key 0 \"$truncated_key\""

done | redis-cli -h "$REDIS_HOST" -p "$REDIS_PORT" --pipe

echo "--- Pipelining complete ---"
echo "--- All keys have been added to Redis ---"
