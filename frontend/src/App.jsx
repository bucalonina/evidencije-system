import { useEffect, useMemo, useState } from "react";
import api from "./api/api";
import "./App.css";

function App() {
    const [notifications, setNotifications] = useState([]);
    const [selectedFiles, setSelectedFiles] = useState([]);
    const [sort, setSort] = useState("");

    const [clients, setClients] = useState([]);
    const [records, setRecords] = useState([]);

    const [filterClient, setFilterClient] = useState("");
    const [filterRecords, setFilterRecords] = useState([]);
    const [showRecordDropdown, setShowRecordDropdown] = useState(false);

    const [selectedClientId, setSelectedClientId] = useState("");
    const [selectedRecordId, setSelectedRecordId] = useState("");

    const [showDeleteRecordBox, setShowDeleteRecordBox] = useState(false);
    const [showDeleteClientBox, setShowDeleteClientBox] = useState(false);
    const [selectedClientForDeleteId, setSelectedClientForDeleteId] = useState("");


    const fetchNotifications = async () => {
        try {
            const response = await api.get(sort ? `/notifications?sort=${sort}` : "/notifications");
            setNotifications(response.data);
            const uniqueRecords = [
                ...new Set(response.data.map((n) => n.recordType).filter(Boolean))
            ];

            setRecords(uniqueRecords.map((type, index) => ({
                id: index,
                type: type
            })));
        } catch (error) {
            console.error("Greška pri učitavanju notifikacija:", error);
        }
    };

    const fetchClients = async () => {
        try {
            const response = await api.get("/clients");
            setClients(response.data);
        } catch (error) {
            console.error("Greška pri učitavanju klijenata:", error);
        }
    };

    useEffect(() => {
        fetchNotifications();
        fetchClients();
    }, [sort]);

    const uploadFiles = async () => {
        if (selectedFiles.length === 0) {
            alert("Prvo izaberi bar jedan Excel fajl.");
            return;
        }

        const formData = new FormData();
        selectedFiles.forEach((file) => formData.append("files", file));

        try {
            await api.post("/excel/upload", formData, {
                headers: { "Content-Type": "multipart/form-data" },
            });

            alert("Excel fajlovi su uspešno učitani.");
            setSelectedFiles([]);
            await fetchNotifications();
            await fetchClients();
        } catch (error) {
            console.error("Greška pri upload-u:", error);
            alert("Došlo je do greške pri upload-u.");
        }
    };

    const loadRecordsForClient = async (clientId) => {
        setSelectedClientId(clientId);
        setSelectedRecordId("");

        if (!clientId) {
            setRecords([]);
            return;
        }

        try {
            const response = await api.get(`/records/client/${clientId}`);
            setRecords(response.data);
        } catch (error) {
            console.error("Greška pri učitavanju evidencija:", error);
            alert("Ne mogu da učitam evidencije za izabranog klijenta.");
        }
    };

    const loadFilterRecordsForClient = async (clientId) => {
        setFilterClient(clientId);
        setFilterRecords([]);

        try {
            if (!clientId) {
                const response = await api.get("/records");
                setRecords(response.data);
            } else {
                const response = await api.get(`/records/client/${clientId}`);
                setRecords(response.data);
            }
        } catch (error) {
            console.error("Greška pri učitavanju evidencija:", error);
        }
    };

    const openDeleteRecordBox = async () => {
        await fetchClients();
        setShowDeleteRecordBox(!showDeleteRecordBox);
        setShowDeleteClientBox(false);
    };

    const openDeleteClientBox = async () => {
        await fetchClients();
        setShowDeleteClientBox(!showDeleteClientBox);
        setShowDeleteRecordBox(false);
    };

    const deleteSelectedRecord = async () => {
        if (!selectedClientId || !selectedRecordId) {
            alert("Izaberi klijenta i evidenciju.");
            return;
        }

        if (!window.confirm("Da li ste sigurni da želite da obrišete ovu evidenciju?")) return;

        try {
            await api.delete(`/records/client/${selectedClientId}/record/${selectedRecordId}`);
            alert("Evidencija je uspešno obrisana.");

            await fetchNotifications();

            const recordsResponse = await api.get(`/records/client/${selectedClientId}`);
            setRecords(recordsResponse.data);
            setSelectedRecordId("");
        } catch (error) {
            console.error("Greška pri brisanju evidencije:", error);
            alert("Došlo je do greške pri brisanju evidencije.");
        }
    };

    const deleteSelectedClient = async () => {
        if (!selectedClientForDeleteId) {
            alert("Izaberi klijenta za brisanje.");
            return;
        }

        if (!window.confirm("Da li ste sigurni da želite da obrišete ovog klijenta i sve njegove evidencije?")) return;

        try {
            await api.delete(`/clients/${selectedClientForDeleteId}`);

            alert("Klijent je uspešno obrisan.");

            setSelectedClientForDeleteId("");
            setShowDeleteClientBox(false);
            setSelectedClientId("");
            setSelectedRecordId("");
            setFilterClient("");
            setFilterRecords([]);
            setRecords([]);

            await fetchNotifications();
            await fetchClients();
        } catch (error) {
            console.error("Greška pri brisanju klijenta:", error);
            alert("Došlo je do greške pri brisanju klijenta.");
        }
    };

    const filteredNotifications = useMemo(() => {
        return notifications.filter((n) => {
            const selectedClientName = clients.find(
                (c) => String(c.id) === String(filterClient)
            )?.name;

            const clientOk = !filterClient || selectedClientName === n.clientName;

            const recordOk =
                filterRecords.length === 0 ||
                filterRecords.includes(n.recordType);

            return clientOk && recordOk;
        });
    }, [notifications, filterClient, filterRecords, clients]);

    const exportToTxt = () => {
        if (filteredNotifications.length === 0) {
            alert("Nema obaveštenja za export.");
            return;
        }



        const content = filteredNotifications
            .map((n, index) => {
                return `${index + 1}.
                ${n.clientName} ${n.recordType} ${n.parameters ?? ""} ${n.nextInspectionDate ?? ""}
----------------------------------------`;
            })
            .join("\n\n");

        const blob = new Blob([content], { type: "text/plain;charset=utf-8" });
        const url = URL.createObjectURL(blob);

        const link = document.createElement("a");
        link.href = url;
        link.download = "obavestenja.txt";
        link.click();

        URL.revokeObjectURL(url);
    };

    const handleExportExcel = async () => {
        if (filteredNotifications.length === 0) {
            alert("Nema obaveštenja za export.");
            return;
        }

        try {
            const exportRows = filteredNotifications.map((n) => ({
                clientName: n.clientName || "",
                parameters: n.parameters || "",
                nextInspectionDate: n.nextInspectionDate || ""
            }));

            const response = await api.post("/notifications/export/xls", exportRows, {
                responseType: "blob",
            });

            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement("a");

            link.href = url;
            link.download = "obavestenja.xls";
            document.body.appendChild(link);
            link.click();

            link.remove();
            window.URL.revokeObjectURL(url);
        } catch (error) {
            console.error("Greška pri exportu Excel fajla:", error);
            alert("Došlo je do greške pri exportu Excel fajla.");
        }
    };


    const getCardClass = (type) => {
        const value = type?.toUpperCase();

        if (value === "RED") return "notification-card red";
        if (value === "ORANGE") return "notification-card orange";
        if (value === "YELLOW") return "notification-card yellow";

        return "notification-card";
    };

    return (
        <div className="page">


            <header className="hero">
                <div className="ornament">ℋ</div>
                <h1>Praćenje evidencija</h1>
                <p>Bez brige i stresa - sistem pamti, ti misliš</p>
            </header>

            <main className="main-card">
                <div className="top-panels">
                <section className="section">
                    <div className="section-heading">
                        <span className="section-icon">☁︎</span>
                        <h2>Unos podataka</h2>
                    </div>

                    <div className="upload-row">
                        <input
                            type="file"                     //tip podatka za uzimanje
                            multiple                         //vise fajlova okej
                            accept=".xls,.xlsx"                       //excel fajlovi, stara i nova verzija
                            onChange={(e) => setSelectedFiles(Array.from(e.target.files))}
                        />

                        <span className="file-count">
                            Izabrano fajlova: {selectedFiles.length}
                        </span>

                        <button className="btn green" onClick={uploadFiles}>
                            ⤴ Upload Excel
                        </button>

                        <button className="btn brown" onClick={openDeleteClientBox}>
                            𐀪 Obriši klijenta
                        </button>

                        <button className="btn muted-red" onClick={openDeleteRecordBox}>
                            ⿻ Obriši evidenciju
                        </button>
                    </div>
                </section>

                {showDeleteClientBox && (
                    <section className="section soft-box">
                        <div className="section-heading small">
                            <h2>Brisanje klijenta</h2>
                        </div>

                        <div className="form-row">
                            <select
                                value={selectedClientForDeleteId}
                                onChange={(e) => setSelectedClientForDeleteId(e.target.value)}
                            >
                                <option value="">-- Izaberi klijenta --</option>
                                {clients.map((client) => (
                                    <option key={client.id} value={client.id}>
                                        {client.name}
                                    </option>
                                ))}
                            </select>

                            <button className="btn brown" onClick={deleteSelectedClient}>
                                Potvrdi brisanje klijenta
                            </button>
                        </div>
                    </section>
                )}

                {showDeleteRecordBox && (
                    <section className="section soft-box">
                        <div className="section-heading small">
                            <h2>Brisanje evidencije</h2>
                        </div>

                        <div className="form-row">
                            <select
                                value={selectedClientId}
                                onChange={(e) => loadRecordsForClient(e.target.value)}
                            >
                                <option value="">-- Izaberi klijenta --</option>
                                {clients.map((client) => (
                                    <option key={client.id} value={client.id}>
                                        {client.name}
                                    </option>
                                ))}
                            </select>

                            <select
                                value={selectedRecordId}
                                onChange={(e) => setSelectedRecordId(e.target.value)}
                            >
                                <option value="">-- Izaberi evidenciju --</option>
                                {records.map((record) => (
                                    <option key={record.id} value={record.id}>
                                        {record.type}
                                    </option>
                                ))}
                            </select>

                            <button className="btn muted-red" onClick={deleteSelectedRecord}>
                                Potvrdi brisanje evidencije
                            </button>
                        </div>
                    </section>
                )}


                <section className="section">
                    <div className="section-heading">
                        <span className="section-icon">⌥</span>
                        <h2> Filteri i sortiranje</h2>
                    </div>

                    <div className="filters-row">
                        <select value={sort} onChange={(e) => setSort(e.target.value)}>
                            <option value="">Bez sortiranja</option>
                            <option value="expiry">Po datumu isteka</option>
                            <option value="color">Po boji</option>
                            <option value="client">Po klijentu</option>
                        </select>

                        <select
                            value={filterClient}
                            onChange={(e) => loadFilterRecordsForClient(e.target.value)}
                        >
                            <option value="">Svi klijenti</option>
                            {clients.map((client) => (
                                <option key={client.id} value={client.id}>
                                    {client.name}
                                </option>
                            ))}
                        </select>

                        <div className="multi-dropdown">
                            <button
                                type="button"
                                className="multi-dropdown-button"
                                onClick={() => setShowRecordDropdown(!showRecordDropdown)}
                            >
                                {filterRecords.length === 0
                                    ? "Sve evidencije"
                                    : `Izabrano evidencija: ${filterRecords.length}`}
                                <span></span>
                            </button>

                            {showRecordDropdown && (
                                <div className="multi-dropdown-menu">
                                    {records.length === 0 ? (
                                        <div className="multi-dropdown-empty">
                                            Nema evidencija za prikaz.
                                        </div>
                                    ) : (
                                        records.map((record) => {
                                            const selected = filterRecords.includes(record.type);

                                            return (
                                                <div
                                                    key={record.id}
                                                    className={selected ? "multi-option selected" : "multi-option"}
                                                    onClick={() => {
                                                        if (selected) {
                                                            setFilterRecords(filterRecords.filter((type) => type !== record.type));
                                                        } else {
                                                            setFilterRecords([...filterRecords, record.type]);
                                                        }
                                                    }}
                                                >
                                                    {record.type}
                                                </div>
                                            );
                                        })
                                    )}
                                </div>
                            )}
                        </div>

                        <button className="btn green" onClick={exportToTxt}>
                            ⤵ Export TXT
                        </button>

                        <button className="btn green" onClick={handleExportExcel}>
                            ⤵ Export Excel
                        </button>

                    </div>
                </section>
                </div>

                <section className="section notifications-section">
                    <div className="notifications-header">
                        <div className="section-heading">
                            <span className="section-icon">🕭</span>
                            <h2>Obaveštenja</h2>
                        </div>

                        <span className="count-pill">
                            {filteredNotifications.length} pronađeno
                        </span>
                    </div>

                    <div className="notifications-list">
                        {filteredNotifications.length === 0 ? (
                            <div className="empty">Nema notifikacija za prikaz.</div>
                        ) : (
                            <div className="notifications-grid">
                                {filteredNotifications.map((n) => (
                                <article key={n.id} className={getCardClass(n.type)}>
                                    <div className="card-menu">•••</div>

                                    <p className="date">{n.nextInspectionDate || "-"}</p>

                                    <h3>{n.clientName}</h3>

                                    <div className="details">
                                        <p>
                                            <span>✍︎ Parametri:</span>
                                            {n.parameters || "-"}
                                        </p>

                                        <p>
                                            <span>🗒 Datum sledećeg:</span>
                                            <strong>{n.nextInspectionDate || "-"}</strong>
                                        </p>

                                        <p>
                                            <span>🏷 Evidencija:</span>
                                            {n.recordType || "-"}
                                        </p>
                                    </div>
                                </article>
                            ))}
                        </div>
                        )} </div>
                </section>
            </main>

            <footer className="footer">
                ℋ Hvala što koristite naš sistem.
            </footer>
        </div>
    );
}

export default App;