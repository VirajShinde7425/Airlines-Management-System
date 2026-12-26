
import { useCallback, useEffect, useState } from "react";

import {
    MapContainer,
    TileLayer,
    Marker,
    Popup,
    useMap,
} from "react-leaflet";

import L from "leaflet";
import "leaflet/dist/leaflet.css";

import api from "../../services/api";

// Available tracking cities
const CITIES = {
    Pune: {
        latitude: 18.5204,
        longitude: 73.8567,
    },
    Mumbai: {
        latitude: 19.0760,
        longitude: 72.8777,
    },
    Delhi: {
        latitude: 28.6139,
        longitude: 77.2090,
    },
    Bengaluru: {
        latitude: 12.9716,
        longitude: 77.5946,
    },
    Hyderabad: {
        latitude: 17.3850,
        longitude: 78.4867,
    },
};

// Move map when selected city changes
function MapViewUpdater({ latitude, longitude }) {

    const map = useMap();

    useEffect(() => {
        map.setView([latitude, longitude], 7);
    }, [map, latitude, longitude]);

    return null;
}

// Custom directional aircraft icon
function getAircraftIcon(heading) {

    const angle = Number.isFinite(heading) ? heading : 0;

    return L.divIcon({
        className: "",
        html: `
            <div style="
                width: 36px;
                height: 36px;
                display: flex;
                align-items: center;
                justify-content: center;
                border-radius: 50%;
                background: #1d4ed8;
                border: 2px solid white;
                box-shadow: 0 2px 6px rgba(0,0,0,0.35);
            ">
                <svg
                    width="24"
                    height="24"
                    viewBox="0 0 24 24"
                    style="transform: rotate(${angle}deg);"
                >
                    <path
                        d="M12 2 L15 10 L22 14 L22 17 L15 15 L15 21 L18 23 L18 25 L12 23 L6 25 L6 23 L9 21 L9 15 L2 17 L2 14 L9 10 Z"
                        fill="white"
                    />
                </svg>
            </div>
        `,
        iconSize: [36, 36],
        iconAnchor: [18, 18],
    });
}

function FlightTracking() {

    const [selectedCity, setSelectedCity] = useState("Pune");
    const [radius, setRadius] = useState(100);

    const [aircraft, setAircraft] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const cityCoordinates = CITIES[selectedCity];

    const fetchAircraft = useCallback(async () => {

        try {

            setLoading(true);
            setError("");

            const response = await api.get("/tracking/nearby", {
                params: {
                    lat: cityCoordinates.latitude,
                    lon: cityCoordinates.longitude,
                    radius: radius,
                },
            });

            setAircraft(response.data);

        } catch (err) {

            console.error("Aircraft tracking error:", err);

            setError(
                err.response?.data?.detail ||
                err.response?.data?.message ||
                "Unable to load aircraft information."
            );

        } finally {

            setLoading(false);
        }

    }, [cityCoordinates.latitude, cityCoordinates.longitude, radius]);

    // Automatically fetch when city or radius changes
    useEffect(() => {

        const timer = setTimeout(() => {
            fetchAircraft();
        }, 0);

        return () => clearTimeout(timer);

    }, [fetchAircraft]);

    return (

        <div className="min-h-screen bg-slate-50 px-5 py-10">

            <div className="mx-auto max-w-7xl">

                {/* Page Header */}
                <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">

                    <div>
                        <h1 className="text-3xl font-extrabold text-slate-900">
                            Live Flight Tracking
                        </h1>

                        <p className="mt-2 text-slate-600">
                            Track aircraft positions using live ADS-B data.
                        </p>
                    </div>

                    <button
                        onClick={fetchAircraft}
                        disabled={loading}
                        className="rounded-lg bg-blue-900 px-6 py-3 font-semibold text-white transition hover:bg-blue-800 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                        {loading ? "Loading..." : "Refresh Aircraft"}
                    </button>

                </div>

                {/* Tracking Controls */}
                <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2">

                    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">

                        <label className="mb-2 block text-sm font-semibold text-slate-700">
                            Select City
                        </label>

                        <select
                            value={selectedCity}
                            onChange={(event) => {
                                setSelectedCity(event.target.value);
                            }}
                            className="w-full rounded-lg border border-slate-300 bg-white px-4 py-3 text-slate-800 outline-none focus:border-blue-700"
                        >
                            {Object.keys(CITIES).map((city) => (
                                <option key={city} value={city}>
                                    {city}
                                </option>
                            ))}
                        </select>

                    </div>

                    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">

                        <label className="mb-2 block text-sm font-semibold text-slate-700">
                            Tracking Radius
                        </label>

                        <select
                            value={radius}
                            onChange={(event) => {
                                setRadius(Number(event.target.value));
                            }}
                            className="w-full rounded-lg border border-slate-300 bg-white px-4 py-3 text-slate-800 outline-none focus:border-blue-700"
                        >
                            {[25, 50, 100, 150, 250].map((value) => (
                                <option key={value} value={value}>
                                    {value} Nautical Miles
                                </option>
                            ))}
                        </select>

                    </div>

                </div>

                {/* Aircraft Statistics */}
                <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2">

                    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">

                        <p className="text-sm font-medium text-slate-500">
                            Aircraft Detected
                        </p>

                        <p className="mt-2 text-3xl font-bold text-blue-900">
                            {aircraft.length}
                        </p>

                    </div>

                    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">

                        <p className="text-sm font-medium text-slate-500">
                            Tracking Area
                        </p>

                        <p className="mt-2 text-xl font-bold text-slate-900">
                            {selectedCity} - {radius} Nautical Miles
                        </p>

                    </div>

                </div>

                {/* Error Message */}
                {error && (
                    <div className="mt-5 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                        {error}
                    </div>
                )}

                {/* Aircraft Map */}
                <div className="mt-6 overflow-hidden rounded-2xl border border-slate-200 shadow-sm">

                    <MapContainer
                        center={[
                            cityCoordinates.latitude,
                            cityCoordinates.longitude,
                        ]}
                        zoom={7}
                        scrollWheelZoom={true}
                        style={{ height: "550px", width: "100%" }}
                    >

                        <MapViewUpdater
                            latitude={cityCoordinates.latitude}
                            longitude={cityCoordinates.longitude}
                        />

                        <TileLayer
                            attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                            url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                        />

                        <Marker
                            position={[
                                cityCoordinates.latitude,
                                cityCoordinates.longitude,
                            ]}
                        >
                            <Popup>
                                {selectedCity} - Tracking Centre
                            </Popup>
                        </Marker>

                        {aircraft.map((plane) => (

                            <Marker
                                key={plane.hex}
                                position={[
                                    plane.latitude,
                                    plane.longitude,
                                ]}
                                icon={getAircraftIcon(plane.heading)}
                            >

                                <Popup>

                                    <div className="min-w-40 space-y-1">

                                        <strong className="text-base">
                                            {plane.callsign || "Unknown Aircraft"}
                                        </strong>

                                        <p>
                                            Registration: {plane.registration || "N/A"}
                                        </p>

                                        <p>
                                            Aircraft: {plane.aircraftType || "N/A"}
                                        </p>

                                        <p>
                                            Altitude: {plane.altitude ?? "N/A"} ft
                                        </p>

                                        <p>
                                            Speed: {plane.speed ?? "N/A"} knots
                                        </p>

                                        <p>
                                            Heading: {plane.heading ?? "N/A"} degrees
                                        </p>

                                        <p>
                                            Last Seen: {plane.lastSeen || "Unknown"}
                                        </p>

                                    </div>

                                </Popup>

                            </Marker>

                        ))}

                    </MapContainer>

                </div>

                <p className="mt-4 text-sm text-slate-500">
                    Aircraft positions are based on public ADS-B data.
                    Coverage and aircraft information may vary.
                </p>

            </div>

        </div>
    );
}

export default FlightTracking;
