#!/bin/bash
# Quick Start Script - K6 Feedback Simulation with Grafana Dashboard
# Location: perform-tests/feedback-simulation/feedback-simulation.sh

set -e  # Exit on error

echo "======================================================================"
echo "  K6 Feedback Simulation                                              "
echo "======================================================================"
echo ""

# Detect script location
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"

if [ "x$INFLUXDB_HTTP_FEEDBACK_SIMULATIONS" == "x" ]; then
  INFLUXDB_HTTP_FEEDBACK_SIMULATIONS="http://localhost:8087/k6"
fi

echo "Using INFLUXDB_HTTP_FEEDBACK_SIMULATIONS=$INFLUXDB_HTTP_FEEDBACK_SIMULATIONS"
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

echo ""

# Get user input for simulation parameters
echo "======================================================================"
echo "  Simulation Configuration"
echo "======================================================================"
echo ""

read -p "Number of Virtual Users [default: 10]: " VUS
VUS=${VUS:-10}

read -p "Duration [default: 5m]: " DURATION
DURATION=${DURATION:-5m}

echo ""
echo "Select scenario:"
echo "  1) light   - 30% VUs, constant load"
echo "  2) normal  - Gradual ramp up/down (default)"
echo "  3) stress  - Progressive increase to 3x VUs"
echo "  4) spike   - Sudden spikes to 5x VUs"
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
echo "======================================================================"
echo "  Configuration Summary"
echo "======================================================================"
echo "  Virtual Users: $VUS"
echo "  Duration:      $DURATION"
echo "  Scenario:      $SCENARIO"
echo "======================================================================"
echo ""

# Confirm before running
read -p "Start simulation? [Y/n]: " CONFIRM
CONFIRM=${CONFIRM:-Y}

if [[ ! $CONFIRM =~ ^[Yy]$ ]]; then
    echo "Cancelled."
    exit 0
fi

echo ""
echo "🎯 Starting K6 simulation..."
echo ""

# Capture start time
START_TIME=$(date '+%Y-%m-%d %H:%M:%S')
START_TIMESTAMP=$(date +%s)

echo "======================================================================"
echo "  ⏰ Start Time: $START_TIME"
echo "======================================================================"
echo ""

# Change to feedback-simulation directory
cd "$SCRIPT_DIR"

echo "======================================================================"
echo ""
echo "📊 View results in Grafana:"
echo "   URL:      http://localhost:3000"
echo "   User:     admin"
echo "   Password: admin"
echo "   Dashboard: K6 Feedback Simulation"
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

# Run K6 with InfluxDB output
k6 run \
    --out influxdb=$INFLUXDB_HTTP_FEEDBACK_SIMULATIONS \
    -e VUS="$VUS" \
    -e DURATION="$DURATION" \
    -e SCENARIO="$SCENARIO" \
    poly-k6-feedback-simulation.js

SIMULATION_EXIT_CODE=$?

# Capture end time and calculate duration
END_TIME=$(date '+%Y-%m-%d %H:%M:%S')
END_TIMESTAMP=$(date +%s)
DURATION_SECONDS=$((END_TIMESTAMP - START_TIMESTAMP))
DURATION_MINUTES=$((DURATION_SECONDS / 60))
REMAINING_SECONDS=$((DURATION_SECONDS % 60))

echo ""
echo "======================================================================"
if [ $SIMULATION_EXIT_CODE -ne 0 ]; then
  echo "  ❌ K6 simulation failed."
else
  echo "  🎉 Simulation Complete!"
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

