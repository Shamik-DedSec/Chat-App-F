# 💬 Java Chat Application with Desktop GUI, Web Frontend & MySQL Integration

This is a **Java-based chat application** featuring both a **Java Swing graphical user interface (GUI)** and a **responsive Web Frontend**, supporting **multi-user cross-platform communication**, **private/public messaging**, and **MySQL-based persistence**. It includes **robust error handling**, **event processing**, and **modular package-based code structure** for maintainability and scalability.

---

## 📁 Project Structure

```text
java-chat-app/
├── database/
│   └── database.sql                  # SQL schema for user & message storage
├── frontend/
│   ├── index.html                    # Web client structure & login modal
│   ├── css/
│   │   └── style.css                 # Responsive dark-mode web chat styling
│   └── js/
│       └── app.js                    # WebSocket browser client logic
├── lib/
│   ├── Java-WebSocket-1.5.6.jar      # Lightweight WebSocket server library
│   └── mysql-connector-j.jar         # MySQL JDBC driver
├── src/
│   └── com/
│       └── chatapp/
│           ├── client/
│           │   └── ClientGUI.java          # Desktop Swing GUI & TCP client logic
│           ├── db/
│           │   └── JdbcConnectivity.java   # MySQL database connectivity utility
│           └── server/
│               └── ServerGUI.java          # Unified TCP + WebSocket server & admin GUI
└── README.md                         # Project overview and setup instructions
```

---

## ✅ Core Features

- 🔐 **User Authentication**
  - Login/registration with username constraints and secure password hashing (bcrypt).
  - Tracks user activity and online status across platforms.

- 💬 **Cross-Platform Messaging System**
  - Supports real-time communication seamlessly between **Desktop Swing clients** and **Web Browser clients**.
  - Supports both public chat and private (1:1) messages with real-time delivery status.

- 🌐 **Unified Client-Server Architecture**
  - Dual-protocol server listens for Desktop TCP socket clients (`port 12346`) and WebSocket browser clients (`port 8080`) simultaneously.
  - Threaded socket and WebSocket session management with efficient message broadcasting.

- 🛠️ **Database Integration**
  - MySQL-backed data persistence with well-structured tables.
  - Messages and user credentials are stored and validated via SQL queries.

---

## ⚙️ Setup Instructions

### 🔧 Prerequisites

- Java JDK 8 or above
- MySQL Server
- JDBC Driver (`mysql-connector-j.jar`)
- Java-WebSocket Library (`Java-WebSocket-1.5.6.jar`) placed in `lib/`

### 🏁 Getting Started

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/java-chat-app.git
   cd java-chat-app
   ```

2. **Configure the MySQL database**

   - Import the schema from `database/database.sql` into your MySQL instance:
     ```bash
     mysql -u root -p < database/database.sql
     ```

   - Update credentials in `src/com/chatapp/db/JdbcConnectivity.java`:
     ```java
     private static final String DB_URL = "jdbc:mysql://localhost:3306/chat_application";
     private static final String DB_USER = "your_mysql_username";
     private static final String DB_PASSWORD = "your_mysql_password";
     ```

3. **Compile and Run**

   - **Compile** all Java packages into a `bin/` directory:
     ```bash
     javac -d bin -cp "lib/*" src/com/chatapp/db/*.java src/com/chatapp/server/*.java src/com/chatapp/client/*.java
     ```

   - Start the **server** (and click **Start Server** in the GUI):
     ```bash
     java -cp "bin;lib/*" com.chatapp.server.ServerGUI
     ```

   - Launch the **Desktop client(s)**:
     ```bash
     java -cp "bin;lib/*" com.chatapp.client.ClientGUI
     ```

   - Launch the **Web client(s)**:
     - Open `frontend/index.html` directly in any modern web browser (or via VS Code Live Server) and click **Connect**.

---

## 🧠 Key Concepts & Architecture

### 🔄 Event Handling

- Desktop listeners are efficiently managed via `ActionListener`, `WindowAdapter`, and `KeyListener` to capture user actions.
- Web frontend events are handled asynchronously via native browser `WebSocket` callbacks (`onopen`, `onmessage`, `onclose`).
- Event delegation ensures only relevant UI components update or trigger processes.

### 🧪 Data Validation

- **Client-side**: Username formats (`^[a-zA-Z0-9_]{3,20}$`) and message lengths (max 2,000 chars) validated via regex and boundary checks on both Desktop and Web clients.
- **Server-side**: Unified session validation and parameterized SQL prepared statements to prevent SQL injection.

### 🧱 Component Integration

- `ServerGUI` bridges `TcpClientHandler` and `WebClientHandler` through a unified `ClientSession` interface so desktop and web users share the same chat room.
- Backend database validation and persistence are handled cleanly through `com.chatapp.db.JdbcConnectivity`.
- Threads manage multiple concurrent clients, and `SwingUtilities.invokeLater` ensures thread-safe UI updates.

---

## 🛡️ Error Handling & Robustness

- Graceful handling of:
  - Invalid login attempts and malformed usernames
  - Database connection issues
  - Unexpected TCP socket or browser WebSocket disconnections
- Ensures system continuity without crashing.

---

## ✨ Code Quality & Innovation

- Modular package-based architecture with **separation of concerns** (`client`, `server`, `db`, `frontend`).
- Unified `ClientSession` abstraction enabling zero-friction desktop-to-web messaging.
- Leverages **regex constraints** on usernames and **password salting/hashing** for secure credential management.
- Indexes in the DB enhance query performance for large-scale message tracking.

---

## 📚 Documentation

### 📌 File & Class Overview

| File | Description |
|------|-------------|
| `com.chatapp.client.ClientGUI` | Manages the desktop Swing UI, username prompt, TCP connection, and message panel. |
| `com.chatapp.server.ServerGUI` | Handles dual TCP & WebSocket listeners, incoming connections, and the server admin GUI. |
| `com.chatapp.db.JdbcConnectivity` | Manages all database transactions, including user authentication and message logs. |
| `database/database.sql` | Defines the schema for user accounts and messages with constraints, indexes, and relationships. |
| `frontend/index.html` | Provides the web browser chat layout and username login modal. |
| `frontend/css/style.css` | Styles the responsive web chat interface, message bubbles, and connection badges. |
| `frontend/js/app.js` | Manages browser WebSocket connections, input validation, and dynamic DOM rendering. |

### 📎 Usage Notes

- The server (`ServerGUI`) must be started before Desktop or Web clients can connect.
- Enter a valid 3–20 character alphanumeric username on either the Desktop GUI or Web interface to join the chat room.
- Desktop and Web clients can send and receive messages with each other in real time.

---

## 🧪 Future Improvements

- ✅ Token-based authentication
- 📱 Mobile app client integration
- 📊 Admin dashboard with user/message analytics

---

## 👨‍💻 Contributing

Pull requests are welcome! For major changes, please open an issue first to discuss what you'd like to change.

---

## 📄 License

MIT License. See `LICENSE` file for more details.