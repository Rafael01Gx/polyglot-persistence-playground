#!/bin/bash
# Quick Start Script - K6 Dashboard Performance Test with Grafana
# Location: perform-tests/feedback-dashboard-tests/feedback-dashboard-tests.sh

set -e  # Exit on error

echo "======================================================================"
echo "  K6 Dashboard Performance Test"
echo "======================================================================"
echo ""

# Detect script location
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"

if [ "x$INFLUXDB_HTTP_PERFORMANCE_TESTS" == "x" ]; then
  INFLUXDB_HTTP_PERFORMANCE_TESTS="http://localhost:8086/k6"
fi

echo "Using INFLUXDB_HTTP_PERFORMANCE_TESTS=$INFLUXDB_HTTP_PERFORMANCE_TESTS"
echo ""

# Function to check if command exists
command_exists() {
    command -v "$1" >/dev/null 2>&1
}

# Check prerequisites
echo "🔍 Checking prerequisites..."
if ! command_exists docker; then
    echo "❌ Docker is not installed. Please install Docker first."
    exit 1
fi

if ! command_exists k6; then
    echo "❌ K6 is not installed. Please install K6 first."
    echo "   Visit: https://k6.io/docs/getting-started/installation/"
    exit 1
fi

echo "✅ All prerequisites are installed"
echo ""

# Check if PolyAnalyzer is running
echo "🔍 Checking if PolyAnalyzer is running..."
if curl -s -f http://localhost:8080/dashboard/metrics >/dev/null 2>&1; then
    echo "✅ PolyAnalyzer is responding"
else
    echo "❌ PolyAnalyzer is not responding at http://localhost:8080"
    echo "   Please start the application before running performance tests."
    exit 1
fi
echo ""

# Start infrastructure
echo "🚀 Starting monitoring infrastructure (InfluxDB + Grafana)..."
cd "$PROJECT_ROOT/perform-tests"
docker compose up -d

echo "⏳ Waiting for services to be ready..."
MAX_RETRIES=10
RETRY_DELAY=5
RETRIES=0

while ! docker ps | grep -q k6-grafana; do
    if [ "$RETRIES" -ge "$MAX_RETRIES" ]; then
        echo "❌ Grafana container is not running after $((MAX_RETRIES * RETRY_DELAY)) seconds"
        exit 1
    fi
    echo "⏳ Retrying in $RETRY_DELAY seconds... ($((RETRIES + 1))/$MAX_RETRIES)"
    sleep "$RETRY_DELAY"
    RETRIES=$((RETRIES + 1))
done

echo "✅ Services are running"
echo ""

# Test connections
echo "🧪 Testing service connections..."

if curl -s -I http://localhost:3000 | grep -q "200 OK"; then
    echo "✅ Grafana is responding"
else
    echo "⚠️  Grafana might not be ready yet"
fi

if curl -s -I http://localhost:8086/ping | grep -q "204"; then
    echo "✅ InfluxDB is responding"
else
    echo "⚠️  InfluxDB might not be ready yet"
fi

echo ""

# Get user input for test parameters
echo "======================================================================"
echo "  Performance Test Configuration"
echo "======================================================================"
echo ""

read -p "Number of Virtual Users [default: 10]: " VUS
VUS=${VUS:-10}

read -p "Duration [default: 30s]: " DURATION
DURATION=${DURATION:-30s}

echo ""
echo "Select scenario:"
echo "  1) light   - 30% VUs, constant load (baseline)"
echo "  2) normal  - Gradual ramp up/down (default)"
echo "  3) stress  - Progressive increase to 3x VUs (find limits)"
echo "  4) spike   - Sudden spikes to 5x VUs (sudden traffic)"
read -p "Choice [1-4, default: 2]: " SCENARIO_CHOICE
SCENARIO_CHOICE=${SCENARIO_CHOICE:-2}

case $SCENARIO_CHOICE in
    1) SCENARIO="light" ;;
    2) SCENARIO="normal" ;;
    3) SCENARIO="stress" ;;
    4) SCENARIO="spike" ;;
    *) SCENARIO="normal" ;;
esac

echo ""
echo "Select time filter:"
echo "  1) all      - No time filter (default)"
echo "  2) 5s       - Last 5 seconds"
echo "  3) 10s      - Last 10 seconds"
echo "  4) 30s      - Last 30 seconds"
echo "  5) 1m       - Last 1 minute"
echo "  6) 5m       - Last 5 minutes"
echo "  7) 10m      - Last 10 minutes"
echo "  8) custom   - Custom start/end time"
read -p "Choice [1-8, default: 1]: " TIME_FILTER_CHOICE
TIME_FILTER_CHOICE=${TIME_FILTER_CHOICE:-1}

case $TIME_FILTER_CHOICE in
    1) TIME_FILTER_TYPE="all" ;;
    2) TIME_FILTER_TYPE="5s" ;;
    3) TIME_FILTER_TYPE="10s" ;;
    4) TIME_FILTER_TYPE="30s" ;;
    5) TIME_FILTER_TYPE="1m" ;;
    6) TIME_FILTER_TYPE="5m" ;;
    7) TIME_FILTER_TYPE="10m" ;;
    8) 
        TIME_FILTER_TYPE="custom"
        echo ""
        echo "Enter custom time range (ISO 8601 format):"
        read -p "Start time (e.g., 2025-12-02T10:00:00Z): " TIME_FILTER_START
        read -p "End time (e.g., 2025-12-02T11:00:00Z): " TIME_FILTER_END
        ;;
    *) TIME_FILTER_TYPE="all" ;;
esac

echo ""
echo "======================================================================"
echo "  Configuration Summary"
echo "======================================================================"
echo "  Virtual Users: $VUS"
echo "  Duration:      $DURATION"
echo "  Scenario:      $SCENARIO"
echo "  Time Filter:   $TIME_FILTER_TYPE"
if [ "$TIME_FILTER_TYPE" = "custom" ]; then
    echo "  Start Time:    $TIME_FILTER_START"
    echo "  End Time:      $TIME_FILTER_END"
fi
echo "  Base URL:      http://localhost:8080"
echo "====================================================================="
echo ""
echo "ℹ️  Each VU will poll all 5 dashboard endpoints every 5 seconds:"
echo "   - GET /dashboard/metrics"
echo "   - GET /dashboard/sentiments"
echo "   - GET /dashboard/topics"
echo "   - GET /dashboard/recent"
echo "   - GET /dashboard/trends"
echo ""

# Confirm before running
read -p "Start performance test? [Y/n]: " CONFIRM
CONFIRM=${CONFIRM:-Y}

if [[ ! $CONFIRM =~ ^[Yy]$ ]]; then
    echo "Cancelled."
    exit 0
fi

echo ""
echo "🎯 Starting K6 performance test..."
echo ""

# Capture start time
START_TIME=$(date '+%Y-%m-%d %H:%M:%S')
START_TIMESTAMP=$(date +%s)

echo "======================================================================"
echo "  ⏰ Start Time: $START_TIME"
echo "======================================================================"
echo ""

# Run K6 with InfluxDB output
cd "$SCRIPT_DIR"

echo "======================================================================"
echo ""
echo "📊 View results in Grafana:"
echo "   URL:      http://localhost:3000"
echo "   User:     admin"
echo "   Password: admin"
echo "   Dashboard: K6 Performance Test Dashboard"
echo ""
echo "🔍 To stop the infrastructure:"
echo "   cd $PROJECT_ROOT/perform-tests"
echo "   docker compose down"
echo ""
echo "🗑️  To stop and remove all data:"
echo "   cd $PROJECT_ROOT/perform-tests"
echo "   docker compose down -v"
echo ""
echo "======================================================================"

k6 run \
    --out influxdb=$INFLUXDB_HTTP_PERFORMANCE_TESTS \
    -e VUS="$VUS" \
    -e DURATION="$DURATION" \
    -e SCENARIO="$SCENARIO" \
    -e TIME_FILTER_TYPE="$TIME_FILTER_TYPE" \
    -e TIME_FILTER_START="$TIME_FILTER_START" \
    -e TIME_FILTER_END="$TIME_FILTER_END" \
    poly-k6-dashboard-performance.js

TEST_EXIT_CODE=$?

# Capture end time and calculate duration
END_TIME=$(date '+%Y-%m-%d %H:%M:%S')
END_TIMESTAMP=$(date +%s)
DURATION_SECONDS=$((END_TIMESTAMP - START_TIMESTAMP))
DURATION_MINUTES=$((DURATION_SECONDS / 60))
REMAINING_SECONDS=$((DURATION_SECONDS % 60))

echo ""
echo "======================================================================"
if [ $TEST_EXIT_CODE -ne 0 ]; then
  echo "  ❌ K6 performance test failed."
else
  echo "  🎉 Performance Test Complete!"
fi
echo "======================================================================"
echo "  ⏰ Start Time:    $START_TIME"
echo "  ⏰ End Time:      $END_TIME"
echo "  ⏱️  Total Duration: ${DURATION_MINUTES}m ${REMAINING_SECONDS}s"
echo "======================================================================"

# Open Grafana in browser (optional)
read -p "Open Grafana in browser? [Y/n]: " OPEN_BROWSER
OPEN_BROWSER=${OPEN_BROWSER:-Y}

if [[ $OPEN_BROWSER =~ ^[Yy]$ ]]; then
    if command_exists xdg-open; then
        xdg-open http://localhost:3000 2>/dev/null &
    elif command_exists open; then
        open http://localhost:3000 2>/dev/null &
    else
        echo "Please open http://localhost:3000 manually in your browser"
    fi
fi

echo ""
echo "✅ Done!"
