const WS_URL = "ws://localhost:8080";
const USERNAME_REGEX = /^[a-zA-Z0-9_]{3,20}$/;

let socket = null;
let currentUsername = "";
let isConnected = false;

const connectBtn = document.getElementById("connect-btn");
const statusBadge = document.getElementById("status-badge");
const chatBox = document.getElementById("chat-box");
const messageForm = document.getElementById("message-form");
const messageInput = document.getElementById("message-input");
const sendBtn = document.getElementById("send-btn");

const loginModal = document.getElementById("login-modal");
const usernameInput = document.getElementById("username-input");
const usernameError = document.getElementById("username-error");
const confirmLoginBtn = document.getElementById("confirm-login-btn");
const cancelLoginBtn = document.getElementById("cancel-login-btn");

connectBtn.addEventListener("click", () => {
    if (!isConnected) {
        usernameError.textContent = "";
        usernameInput.value = "";
        loginModal.classList.remove("hidden");
        usernameInput.focus();
    } else {
        disconnect();
    }
});

cancelLoginBtn.addEventListener("click", () => {
    loginModal.classList.add("hidden");
});

confirmLoginBtn.addEventListener("click", attemptConnect);
usernameInput.addEventListener("keypress", (e) => {
    if (e.key === "Enter") attemptConnect();
});

function attemptConnect() {
    const username = usernameInput.value.trim();
    if (!USERNAME_REGEX.test(username)) {
        usernameError.textContent = "Invalid username! Must be 3-20 alphanumeric characters.";
        return;
    }

    currentUsername = username;
    loginModal.classList.add("hidden");
    connectWebSocket();
}

function connectWebSocket() {
    socket = new WebSocket(WS_URL);

    socket.onopen = () => {
        socket.send(currentUsername);
        isConnected = true;
        updateUIState(true);
    };

    socket.onmessage = (event) => {
        const text = event.data;
        renderServerMessage(text);
    };

    socket.onclose = () => {
        if (isConnected) {
            appendSystemMessage("Disconnected from server.");
        }
        isConnected = false;
        updateUIState(false);
    };

    socket.onerror = () => {
        appendSystemMessage("Connection error. Make sure ServerGUI is running.");
    };
}

function disconnect() {
    if (socket && isConnected) {
        socket.send("/quit");
        socket.close();
    }
}

messageForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const message = messageInput.value.trim();
    if (!message || !isConnected) return;

    socket.send(message);
    appendChatBubble("You", message, true);
    messageInput.value = "";
});

function renderServerMessage(rawText) {
    const match = rawText.match(/^\[([^\]]+)\]:\s(.*)$/);
    if (match) {
        const sender = match[1];
        const body = match[2];
        appendChatBubble(sender, body, false);
    } else {
        appendSystemMessage(rawText);
    }
}

function appendChatBubble(sender, text, isOutgoing) {
    const div = document.createElement("div");
    div.className = `msg ${isOutgoing ? "outgoing" : "incoming"}`;

    if (!isOutgoing) {
        const senderSpan = document.createElement("span");
        senderSpan.className = "sender";
        senderSpan.textContent = sender;
        div.appendChild(senderSpan);
    }

    const textNode = document.createTextNode(text);
    div.appendChild(textNode);

    chatBox.appendChild(div);
    chatBox.scrollTop = chatBox.scrollHeight;
}

function appendSystemMessage(text) {
    const div = document.createElement("div");
    div.className = "system-msg";
    div.textContent = text;
    chatBox.appendChild(div);
    chatBox.scrollTop = chatBox.scrollHeight;
}

function updateUIState(connected) {
    if (connected) {
        statusBadge.textContent = `Connected as ${currentUsername}`;
        statusBadge.className = "badge connected";
        connectBtn.textContent = "Disconnect";
        connectBtn.className = "btn danger";
        messageInput.disabled = false;
        sendBtn.disabled = false;
        messageInput.focus();
    } else {
        statusBadge.textContent = "Disconnected";
        statusBadge.className = "badge disconnected";
        connectBtn.textContent = "Connect";
        connectBtn.className = "btn primary";
        messageInput.disabled = true;
        sendBtn.disabled = true;
    }
}