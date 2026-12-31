const API_BASE = "http://localhost:8080";
(() => {
    const profileStorageKey = "reeltime-profile";
    const state = {
        city: "",
        movies: [],
        selectedMovie: null,
        shows: [],
        selectedShow: null,
        seats: [],
        selectedSeats: new Set(),
        profile: readSavedProfile()
    };

    const elements = {
        city: document.querySelector("#city-select"),
        theatreCount: document.querySelector("#theatre-count"),
        movieList: document.querySelector("#movie-list"),
        showDate: document.querySelector("#show-date"),
        showList: document.querySelector("#show-list"),
        seatSection: document.querySelector("#seat-section"),
        seatMap: document.querySelector("#seat-map"),
        seatShowLabel: document.querySelector("#seat-show-label"),
        summaryEmpty: document.querySelector("#summary-empty"),
        summaryContent: document.querySelector("#summary-content"),
        summaryMovie: document.querySelector("#summary-movie-title"),
        summaryTime: document.querySelector("#summary-show-time"),
        summaryTheatre: document.querySelector("#summary-theatre"),
        summarySeats: document.querySelector("#summary-seats"),
        summaryTotal: document.querySelector("#summary-total"),
        bookingForm: document.querySelector("#booking-form"),
        confirmButton: document.querySelector("#confirm-button"),
        name: document.querySelector("#customer-name"),
        email: document.querySelector("#customer-email"),
        phone: document.querySelector("#customer-phone"),
        confirmation: document.querySelector("#confirmation"),
        historyList: document.querySelector("#history-list"),
        refreshHistory: document.querySelector("#refresh-history"),
        profileBadge: document.querySelector("#profile-badge"),
        loadingBanner: document.querySelector("#loading-banner"),
        loadingMessage: document.querySelector("#loading-message"),
        errorBanner: document.querySelector("#error-banner"),
        errorMessage: document.querySelector("#error-message")
    };

    let activeLoads = 0;

    function readSavedProfile() {
        try {
            const profile = JSON.parse(localStorage.getItem(profileStorageKey));
            return profile && profile.id ? profile : null;
        } catch {
            return null;
        }
    }

    async function api(path, options = {}) {
              const response = await fetch(API_BASE + path, {
            headers: { "Content-Type": "application/json", ...(options.headers || {}) },
            ...options
        });
        let body = null;
        try {
            body = await response.json();
        } catch {
            body = null;
        }
        if (!response.ok) {
            const error = new Error(body?.message || `Request failed (${response.status})`);
            error.status = response.status;
            throw error;
        }
        return body;
    }

    async function withLoading(message, operation) {
        activeLoads += 1;
        elements.loadingMessage.textContent = message;
        elements.loadingBanner.hidden = false;
        try {
            return await operation();
        } finally {
            activeLoads -= 1;
            if (activeLoads === 0) {
                elements.loadingBanner.hidden = true;
            }
        }
    }

    function showError(message) {
        elements.errorMessage.textContent = message;
        elements.errorBanner.hidden = false;
    }

    function clearError() {
        elements.errorBanner.hidden = true;
        elements.errorMessage.textContent = "";
    }

    function localDateString(date) {
        const year = date.getFullYear();
        const month = String(date.getMonth() + 1).padStart(2, "0");
        const day = String(date.getDate()).padStart(2, "0");
        return `${year}-${month}-${day}`;
    }

    function formatShowTime(value) {
        return new Date(value).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
    }

    function formatShowDate(value) {
        return new Date(value).toLocaleDateString([], { weekday: "short", month: "short", day: "numeric" });
    }

    function formatMoney(amount) {
        return new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 }).format(amount);
    }

    function normalizedPhone(value) {
        return value.replace(/[\s()-]/g, "");
    }

    function setSavedProfile(profile) {
        state.profile = profile;
        elements.profileBadge.textContent = profile ? profile.name : "Guest";
        if (profile) {
            elements.name.value = profile.name || "";
            elements.email.value = profile.email || "";
            elements.phone.value = profile.phone || "";
            try {
                localStorage.setItem(profileStorageKey, JSON.stringify(profile));
            } catch {
                showError("Your profile was created, but this browser could not save it for your next visit.");
            }
        } else {
            try {
                localStorage.removeItem(profileStorageKey);
            } catch {
                // Browser storage may be disabled; current-session booking still works.
            }
        }
    }

    async function loadCities() {
        try {
            await withLoading("Finding cities…", async () => {
                const cities = await api("/api/cities");
                elements.city.replaceChildren(new Option("Choose a city", ""));
                cities.forEach(city => elements.city.add(new Option(city, city)));
                elements.city.disabled = cities.length === 0;
                if (cities.length === 0) {
                    elements.movieList.replaceChildren(emptyMessage("No cities are available yet."));
                    elements.theatreCount.textContent = "No cinemas are listed.";
                }
            });
        } catch (error) {
            showError(error.message || "Could not load cities. Please refresh the page.");
            elements.city.disabled = true;
        }
    }

    async function loadCityCatalog() {
        if (!state.city) {
            return;
        }
        state.selectedMovie = null;
        state.selectedShow = null;
        state.shows = [];
        state.seats = [];
        state.selectedSeats.clear();
        elements.showDate.disabled = false;
        elements.seatSection.hidden = true;
        elements.showList.replaceChildren(emptyMessage("Select a movie to see showtimes."));
        updateSummary();
        try {
            await withLoading("Finding movies and cinemas…", async () => {
                const [movies, theatres] = await Promise.all([
                    api(`/api/movies?city=${encodeURIComponent(state.city)}`),
                    api(`/api/theatres?city=${encodeURIComponent(state.city)}`)
                ]);
                state.movies = movies;
                elements.theatreCount.textContent = theatres.length === 1
                    ? "1 cinema in this city"
                    : `${theatres.length} cinemas in this city`;
                renderMovies();
            });
        } catch (error) {
            state.movies = [];
            elements.movieList.replaceChildren(emptyMessage("Movies could not be loaded."));
            showError(error.message || "Could not load the city catalogue.");
        }
    }

    function renderMovies() {
        elements.movieList.replaceChildren();
        if (state.movies.length === 0) {
            elements.movieList.append(emptyMessage("No movies are showing in this city right now."));
            return;
        }

        state.movies.forEach((movie, index) => {
            const card = document.createElement("button");
            card.type = "button";
            card.className = `movie-card${state.selectedMovie?.id === movie.id ? " selected" : ""}`;
            card.setAttribute("aria-pressed", String(state.selectedMovie?.id === movie.id));

            const poster = document.createElement("div");
            poster.className = "movie-poster";
            poster.style.background = posterGradients[index % posterGradients.length];
            if (movie.posterUrl) {
                const image = document.createElement("img");
                image.src = movie.posterUrl;
                image.alt = "";
                image.loading = "lazy";
                image.addEventListener("error", () => image.remove());
                poster.append(image);
            }
            const genre = document.createElement("span");
            genre.className = "poster-genre";
            genre.textContent = movie.genre || "Now showing";
            poster.append(genre);

            const info = document.createElement("div");
            info.className = "movie-info";
            const title = document.createElement("strong");
            title.textContent = movie.title;
            const details = document.createElement("span");
            details.textContent = [movie.language, movie.durationMinutes ? `${movie.durationMinutes} min` : ""]
                .filter(Boolean).join(" · ");
            info.append(title, details);
            card.append(poster, info);
            card.addEventListener("click", () => selectMovie(movie));
            elements.movieList.append(card);
        });
    }

    async function selectMovie(movie) {
        clearError();
        state.selectedMovie = movie;
        state.selectedShow = null;
        state.seats = [];
        state.selectedSeats.clear();
        elements.seatSection.hidden = true;
        updateSummary();
        renderMovies();
        await loadShows();
    }

    async function loadShows(preserveSelection = false) {
        if (!state.city || !state.selectedMovie || !elements.showDate.value) {
            return;
        }
        const selectedShowId = preserveSelection ? state.selectedShow?.id : null;
        if (!preserveSelection) {
            state.selectedShow = null;
            state.seats = [];
            state.selectedSeats.clear();
            elements.seatSection.hidden = true;
            updateSummary();
        }
        try {
            await withLoading("Finding showtimes…", async () => {
                const params = new URLSearchParams({
                    city: state.city,
                    date: elements.showDate.value,
                    movieId: String(state.selectedMovie.id)
                });
                state.shows = await api(`/api/shows?${params}`);
                if (selectedShowId) {
                    state.selectedShow = state.shows.find(show => show.id === selectedShowId) || null;
                    if (!state.selectedShow) {
                        elements.seatSection.hidden = true;
                        state.seats = [];
                        state.selectedSeats.clear();
                        updateSummary();
                    }
                }
                renderShows();
            });
        } catch (error) {
            state.shows = [];
            state.selectedShow = null;
            elements.seatSection.hidden = true;
            updateSummary();
            elements.showList.replaceChildren(emptyMessage("Showtimes could not be loaded."));
            showError(error.message || "Could not load showtimes.");
        }
    }

    function renderShows() {
        elements.showList.replaceChildren();
        if (state.shows.length === 0) {
            elements.showList.append(emptyMessage("No showtimes found for this movie and date. Try another day."));
            return;
        }

        state.shows.forEach(show => {
            const card = document.createElement("button");
            card.type = "button";
            card.className = `show-card${state.selectedShow?.id === show.id ? " selected" : ""}`;
            card.setAttribute("aria-pressed", String(state.selectedShow?.id === show.id));
            card.disabled = show.availableSeats < 1;
            const time = document.createElement("strong");
            time.textContent = formatShowTime(show.startAt);
            const venue = document.createElement("span");
            venue.textContent = `${show.theatre.name} · ${show.theatre.address}`;
            const availability = document.createElement("small");
            availability.textContent = show.availableSeats > 0 ? `${show.availableSeats} seats left` : "Fully booked";
            card.append(time, venue, availability);
            card.addEventListener("click", () => selectShow(show));
            elements.showList.append(card);
        });
    }

    async function selectShow(show) {
        clearError();
        state.selectedShow = show;
        state.selectedSeats.clear();
        elements.seatSection.hidden = false;
        elements.seatShowLabel.textContent = `${show.theatre.name} · ${formatShowTime(show.startAt)} · ${formatMoney(show.ticketPrice)} per seat`;
        renderShows();
        updateSummary();
        await loadSeats();
        elements.seatSection.scrollIntoView({ behavior: "smooth", block: "nearest" });
    }

    async function loadSeats() {
        if (!state.selectedShow) {
            return;
        }
        try {
            await withLoading("Checking the live seat map…", async () => {
                state.seats = await api(`/api/shows/${state.selectedShow.id}/seats`);
                renderSeats();
            });
        } catch (error) {
            state.seats = [];
            elements.seatMap.replaceChildren(emptyMessage("Seat availability could not be loaded."));
            showError(error.message || "Could not load seat availability.");
        }
    }

    function renderSeats() {
        elements.seatMap.replaceChildren();
        if (state.seats.length === 0) {
            elements.seatMap.append(emptyMessage("This show has no seat rows available."));
            return;
        }

        const rows = new Map();
        state.seats.forEach(seat => {
            const rowName = seat.seatLabel.match(/^[A-Z]+/)?.[0] || "Seats";
            if (!rows.has(rowName)) {
                rows.set(rowName, []);
            }
            rows.get(rowName).push(seat);
        });

        rows.forEach(rowSeats => {
            const row = document.createElement("div");
            row.className = "seat-row";
            rowSeats.forEach(seat => {
                const button = document.createElement("button");
                const selected = state.selectedSeats.has(seat.seatLabel);
                const booked = seat.status !== "AVAILABLE";
                button.type = "button";
                button.className = `seat-button${booked ? " booked" : selected ? " selected" : ""}`;
                button.textContent = seat.seatLabel;
                button.disabled = booked;
                button.setAttribute("aria-label", `${seat.seatLabel}, ${booked ? "booked" : selected ? "selected" : "available"}`);
                button.setAttribute("aria-pressed", String(selected));
                if (!booked) {
                    button.addEventListener("click", () => toggleSeat(seat.seatLabel));
                }
                row.append(button);
            });
            elements.seatMap.append(row);
        });
    }

    function toggleSeat(seatLabel) {
        clearError();
        if (state.selectedSeats.has(seatLabel)) {
            state.selectedSeats.delete(seatLabel);
        } else if (state.selectedSeats.size >= 9) {
            showError("You can select up to 9 seats per booking.");
            return;
        } else {
            state.selectedSeats.add(seatLabel);
        }
        renderSeats();
        updateSummary();
    }

    function updateSummary() {
        const hasSeats = Boolean(state.selectedShow && state.selectedSeats.size > 0);
        elements.summaryEmpty.hidden = hasSeats;
        elements.summaryContent.hidden = !hasSeats;
        elements.confirmButton.disabled = !hasSeats;
        if (!hasSeats) {
            return;
        }

        const show = state.selectedShow;
        const labels = [...state.selectedSeats].sort();
        elements.summaryMovie.textContent = show.movie.title;
        elements.summaryTime.textContent = `${formatShowDate(show.startAt)} · ${formatShowTime(show.startAt)}`;
        elements.summaryTheatre.textContent = show.theatre.name;
        elements.summarySeats.textContent = labels.join(", ");
        elements.summaryTotal.textContent = formatMoney(Number(show.ticketPrice) * labels.length);
    }

    async function getOrCreateProfile() {
        const details = {
            name: elements.name.value.trim(),
            email: elements.email.value.trim(),
            phone: elements.phone.value.trim()
        };
        const saved = state.profile;
        if (saved && saved.email.toLowerCase() === details.email.toLowerCase()
                && normalizedPhone(saved.phone) === normalizedPhone(details.phone)) {
            return saved;
        }

        const profile = await api("/api/profiles", {
            method: "POST",
            body: JSON.stringify(details)
        });
        setSavedProfile(profile);
        return profile;
    }

    async function submitBooking(event) {
        event.preventDefault();
        clearError();
        if (!elements.bookingForm.reportValidity() || !state.selectedShow || state.selectedSeats.size === 0) {
            return;
        }

        elements.confirmButton.disabled = true;
        elements.confirmButton.querySelector("span:first-child").textContent = "Confirming…";
        try {
            await withLoading("Creating your booking…", async () => {
                const profile = await getOrCreateProfile();
                const booking = await api(`/api/bookings/shows/${state.selectedShow.id}`, {
                    method: "POST",
                    body: JSON.stringify({ profileId: profile.id, seatLabels: [...state.selectedSeats] })
                });
                renderConfirmation(booking);
                state.selectedSeats.clear();
                await Promise.all([loadSeats(), loadShows(true), loadHistory()]);
            });
        } catch (error) {
            showError(error.message || "Booking could not be completed. Please try again.");
            if (error.status === 409) {
                await loadSeats();
                await loadShows();
            }
        } finally {
            elements.confirmButton.querySelector("span:first-child").textContent = "Confirm booking";
            updateSummary();
        }
    }

    function renderConfirmation(booking) {
        const heading = document.createElement("h3");
        heading.textContent = "You're going to the movies!";
        const details = document.createElement("p");
        details.append("Booking ");
        const code = document.createElement("span");
        code.className = "confirmation-code";
        code.textContent = `#${booking.id}`;
        details.append(code, ` · ${booking.movieName} at ${booking.theatreName} · Seats ${booking.seatLabels.join(", ")} · Total ${formatMoney(booking.totalAmount)}. Payment is simulated for this demo.`);
        elements.confirmation.replaceChildren(heading, details);
        elements.confirmation.hidden = false;
        elements.confirmation.scrollIntoView({ behavior: "smooth", block: "center" });
    }

    async function loadHistory() {
        elements.refreshHistory.hidden = !state.profile;
        if (!state.profile) {
            elements.historyList.replaceChildren(emptyMessage("Your confirmed tickets will show up here after your first booking."));
            return;
        }
        try {
            await withLoading("Loading your tickets…", async () => {
                const bookings = await api(`/api/bookings?profileId=${encodeURIComponent(state.profile.id)}`);
                renderHistory(bookings);
            });
        } catch (error) {
            if (error.status === 404) {
                setSavedProfile(null);
                elements.historyList.replaceChildren(emptyMessage("Your saved profile is no longer in this demo database. Create a new profile with your next booking."));
            } else {
                showError(error.message || "Could not load booking history.");
                elements.historyList.replaceChildren(emptyMessage("Booking history could not be loaded."));
            }
        }
    }

    function renderHistory(bookings) {
        elements.historyList.replaceChildren();
        if (bookings.length === 0) {
            elements.historyList.append(emptyMessage("No bookings yet. Your next movie night is waiting."));
            return;
        }

        bookings.forEach(booking => {
            const card = document.createElement("article");
            card.className = "history-card";
            const main = document.createElement("div");
            main.className = "history-card-main";
            const title = document.createElement("strong");
            title.textContent = booking.movieName;
            const details = document.createElement("p");
            details.textContent = `${booking.theatreName} · ${booking.seatLabels.join(", ")} · ${new Date(booking.bookedAt).toLocaleString()}`;
            main.append(title, details);

            const side = document.createElement("div");
            side.className = "history-card-side";
            const total = document.createElement("strong");
            total.textContent = formatMoney(booking.totalAmount);
            const status = document.createElement("span");
            status.className = `status-pill${booking.status === "CANCELLED" ? " cancelled" : ""}`;
            status.textContent = booking.status;
            side.append(total, status);
            if (booking.status === "CONFIRMED") {
                const cancel = document.createElement("button");
                cancel.type = "button";
                cancel.className = "cancel-button";
                cancel.textContent = "Cancel ticket";
                cancel.addEventListener("click", () => cancelBooking(booking, cancel));
                side.append(cancel);
            }
            card.append(main, side);
            elements.historyList.append(card);
        });
    }

    async function cancelBooking(booking, button) {
        clearError();
        button.disabled = true;
        button.textContent = "Cancelling…";
        try {
            await withLoading("Cancelling your ticket…", async () => {
                await api(`/api/bookings/${booking.id}/cancel`, {
                    method: "POST",
                    body: JSON.stringify({ profileId: state.profile.id })
                });
                await loadHistory();
                if (state.selectedShow?.id === booking.showId) {
                    await Promise.all([loadSeats(), loadShows(true)]);
                }
            });
        } catch (error) {
            showError(error.message || "The booking could not be cancelled.");
            await loadHistory();
        }
    }

    function emptyMessage(message) {
        const paragraph = document.createElement("p");
        paragraph.className = "empty-state";
        paragraph.textContent = message;
        return paragraph;
    }

    const posterGradients = [
        "linear-gradient(145deg, #53394c, #191727 63%, #dc805e)",
        "linear-gradient(145deg, #1d5b6b, #171a31 65%, #ca7e63)",
        "linear-gradient(145deg, #6d4a3e, #241f35 67%, #e0ad5b)",
        "linear-gradient(145deg, #364765, #211c35 64%, #bc6e76)"
    ];

    elements.city.addEventListener("change", async () => {
        clearError();
        state.city = elements.city.value;
        if (!state.city) {
            state.movies = [];
            elements.theatreCount.textContent = "Choose a city to get started.";
            elements.movieList.replaceChildren(emptyMessage("Choose a city to explore movies."));
            elements.showDate.disabled = true;
            return;
        }
        await loadCityCatalog();
    });

    elements.showDate.addEventListener("change", () => loadShows());
    elements.bookingForm.addEventListener("submit", submitBooking);
    elements.refreshHistory.addEventListener("click", loadHistory);
    document.querySelector("#dismiss-error").addEventListener("click", clearError);

    const today = new Date();
    const tomorrow = new Date(today);
    tomorrow.setDate(today.getDate() + 1);
    elements.showDate.min = localDateString(today);
    elements.showDate.value = localDateString(tomorrow);
    if (state.profile) {
        elements.name.value = state.profile.name || "";
        elements.email.value = state.profile.email || "";
        elements.phone.value = state.profile.phone || "";
        elements.profileBadge.textContent = state.profile.name;
    }

    loadCities();
    loadHistory();
})();