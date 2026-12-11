
import { useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";
import api from "../services/api";
import { getCurrentUser } from "../services/authService";
import "./Chat.css";

const SUPPORTED_LANGUAGES = [
    "English", "Hindi", "Odia", "Bengali", "Tamil",
    "Telugu", "Kannada", "Malayalam", "Marathi",
    "Gujarati", "Punjabi", "Urdu", "Spanish", "French",
    "German", "Japanese", "Korean", "Chinese", "Arabic",
    "Portuguese", "Russian"
];

function Chat() {
    const [chats, setChats] = useState([]);
    const [selectedChat, setSelectedChat] = useState(null);
    const [messages, setMessages] = useState([]);
    const [message, setMessage] = useState("");
    const [currentUser, setCurrentUser] = useState("");
    const [correcting, setCorrecting] = useState(false);

    const [preferredLanguage, setPreferredLanguage] = useState("English");
    const [savingLanguage, setSavingLanguage] = useState(false);
    const [languageError, setLanguageError] = useState("");

    const [originalMessages, setOriginalMessages] = useState({});

    const [searchQuery, setSearchQuery] = useState("");
    const [searchResults, setSearchResults] = useState([]);
    const [searching, setSearching] = useState(false);
    const [startingChatId, setStartingChatId] = useState(null);

    const [loading, setLoading] = useState(true);
    const [messagesLoading, setMessagesLoading] = useState(false);
    const [sending, setSending] = useState(false);
    const [wsConnected, setWsConnected] = useState(false);

    const [error, setError] = useState("");
    const [searchError, setSearchError] = useState("");

    const stompClientRef = useRef(null);

    // Load existing conversations
    const loadConversations = async () => {
        const response = await api.get("/conversations");

        const formattedChats = response.data.map((conversation) => ({
            id: conversation.conversationId,
            participantId: conversation.participantId,
            name: conversation.participantUsername,
            message: "Start a conversation",
            time: new Date(conversation.createdAt).toLocaleDateString(),
            online: false
        }));

        setChats(formattedChats);
        return formattedChats;
    };

    // Load current user and conversations
    useEffect(() => {
        const loadData = async () => {
            try {
                const userResponse = await getCurrentUser();

                setCurrentUser(userResponse.username);
                setPreferredLanguage(
                    userResponse.preferredLanguage || "English"
                );

                const loadedChats = await loadConversations();

                if (loadedChats.length > 0) {
                    setSelectedChat(loadedChats[0]);
                }
            } catch (err) {
                console.error("Failed to load chat data:", err);
                setError("Unable to load your conversations.");
            } finally {
                setLoading(false);
            }
        };

        loadData();
    }, []);

    // Update preferred language
    const handleLanguageChange = async (e) => {
        const newLanguage = e.target.value;
        const previousLanguage = preferredLanguage;

        setPreferredLanguage(newLanguage);
        setSavingLanguage(true);
        setLanguageError("");

        try {
            await api.put("/users/language", {
                preferredLanguage: newLanguage
            });
        } catch (err) {
            console.error("Failed to update language:", err);

            setPreferredLanguage(previousLanguage);
            setLanguageError("Could not save language. Try again.");
        } finally {
            setSavingLanguage(false);
        }
    };

    // Search users by username
    useEffect(() => {
        const username = searchQuery.trim();

        if (username.length < 2) {
            setSearchResults([]);
            setSearchError("");
            setSearching(false);
            return;
        }

        let cancelled = false;

        const timer = setTimeout(async () => {
            setSearching(true);
            setSearchError("");

            try {
                const response = await api.get("/users/search", {
                    params: { username }
                });

                if (!cancelled) {
                    setSearchResults(response.data);
                }
            } catch (err) {
                console.error("User search failed:", err);

                if (!cancelled) {
                    setSearchError("Unable to search users.");
                }
            } finally {
                if (!cancelled) {
                    setSearching(false);
                }
            }
        }, 400);

        return () => {
            cancelled = true;
            clearTimeout(timer);
        };
    }, [searchQuery]);

    // Load message history and establish WebSocket connection
    useEffect(() => {
        if (!selectedChat || !currentUser) return;

        let cancelled = false;
        let client = null;

        const connectToChat = async () => {
            setMessagesLoading(true);
            setMessages([]);
            setOriginalMessages({});
            setWsConnected(false);

            try {
                const response = await api.get(
                    `/conversations/${selectedChat.id}/messages`
                );

                if (cancelled) return;

                setMessages(response.data);
                setMessagesLoading(false);

                const token = localStorage.getItem("token");

                if (!token) {
                    throw new Error("Authentication token not found.");
                }

                client = new Client({
                    brokerURL: import.meta.env.VITE_WS_URL || "ws://localhost:8080/ws",

                    connectHeaders: {
                        Authorization: `Bearer ${token}`
                    },

                    reconnectDelay: 5000,

                    onConnect: () => {
                        if (cancelled) return;

                        setWsConnected(true);

                        console.log(
                            `Connected to conversation ${selectedChat.id}`
                        );

                        client.subscribe(
                            `/topic/conversations/${selectedChat.id}`,
                            (frame) => {
                                try {
                                    const receivedMessage = JSON.parse(frame.body);

                                    setMessages((previousMessages) => {
                                        const alreadyExists = previousMessages.some(
                                            (msg) => msg.id === receivedMessage.id
                                        );

                                        if (alreadyExists) {
                                            return previousMessages;
                                        }

                                        return [
                                            ...previousMessages,
                                            receivedMessage
                                        ];
                                    });
                                } catch (err) {
                                    console.error(
                                        "Could not process received message:",
                                        err
                                    );
                                }
                            }
                        );
                    },

                    onWebSocketClose: () => {
                        setWsConnected(false);
                    },

                    onWebSocketError: (err) => {
                        console.error("WebSocket error:", err);
                        setWsConnected(false);
                    },

                    onStompError: (frame) => {
                        console.error(
                            "STOMP error:",
                            frame.headers.message
                        );
                    }
                });

                if (!cancelled) {
                    stompClientRef.current = client;
                    client.activate();
                }
            } catch (err) {
                console.error("Failed to load/connect to chat:", err);

                if (!cancelled) {
                    setMessagesLoading(false);
                }
            }
        };

        connectToChat();

        return () => {
            cancelled = true;
            setWsConnected(false);

            if (stompClientRef.current === client) {
                stompClientRef.current = null;
            }

            if (client) {
                client.deactivate();
            }
        };
    }, [selectedChat, currentUser]);

    // Start a conversation with a selected user
    const handleStartChat = async (user) => {
        if (startingChatId !== null) return;

        setStartingChatId(user.id);
        setSearchError("");

        try {
            const existingChat = chats.find(
                (chat) => chat.participantId === user.id
            );

            if (existingChat) {
                setSelectedChat(existingChat);
            } else {
                const response = await api.post("/conversations", {
                    participantId: user.id
                });

                const updatedChats = await loadConversations();

                const newChat = updatedChats.find(
                    (chat) => chat.id === response.data.conversationId
                );

                if (!newChat) {
                    throw new Error("Conversation could not be loaded.");
                }

                setSelectedChat(newChat);
            }

            setSearchQuery("");
            setSearchResults([]);
        } catch (err) {
            console.error("Failed to start conversation:", err);

            setSearchError(
                err.response?.data?.message ||
                "Unable to start conversation. Please try again."
            );
        } finally {
            setStartingChatId(null);
        }
    };

    // Improve message using Gemini AI
    const handleCorrectMessage = async () => {
        const content = message.trim();

        if (!content || correcting || sending) return;

        setCorrecting(true);

        try {
            const response = await api.post("/ai/correct", {
                message: content
            });

            if (response.data.corrected) {
                setMessage(response.data.corrected);
            }
        } catch (err) {
            console.error("AI correction failed:", err);
            alert("Unable to improve message. Please try again.");
        } finally {
            setCorrecting(false);
        }
    };

    // Send message through WebSocket
    const handleSendMessage = (e) => {
        e.preventDefault();

        const content = message.trim();
        const client = stompClientRef.current;

        if (!content || !selectedChat || sending || correcting) return;

        if (!client || !client.connected) {
            alert("Not connected to chat. Please wait a moment and try again.");
            return;
        }

        try {
            setSending(true);

            client.publish({
                destination: `/app/chat/${selectedChat.id}`,
                body: JSON.stringify({ content })
            });

            setMessage("");
        } catch (err) {
            console.error("Failed to send message:", err);
            alert("Message could not be sent. Please try again.");
        } finally {
            setSending(false);
        }
    };

    // Toggle original / translated message
    const toggleMessageLanguage = (messageId) => {
        setOriginalMessages((previous) => ({
            ...previous,
            [messageId]: !previous[messageId]
        }));
    };

    const formatTime = (date) => {
        return new Date(date).toLocaleTimeString([], {
            hour: "2-digit",
            minute: "2-digit"
        });
    };

    return (
        <div className="chat-dashboard">

            {/* SIDEBAR */}
            <aside className="chat-sidebar">

                <div className="sidebar-header">
                    <div className="chat-logo">
                        <span>E</span>
                        <h2>EaseChat</h2>
                    </div>

                    <div className="profile-avatar">
                        {currentUser.charAt(0).toUpperCase() || "P"}
                    </div>
                </div>

                {/* LANGUAGE PREFERENCE */}
                <div className="language-settings">
                    <label htmlFor="preferred-language">
                        Your preferred language
                    </label>

                    <select
                        id="preferred-language"
                        value={preferredLanguage}
                        onChange={handleLanguageChange}
                        disabled={savingLanguage}
                    >
                        {SUPPORTED_LANGUAGES.map((language) => (
                            <option key={language} value={language}>
                                {language}
                            </option>
                        ))}
                    </select>

                    {savingLanguage && (
                        <small>Saving language...</small>
                    )}

                    {languageError && (
                        <small className="language-error">
                            {languageError}
                        </small>
                    )}
                </div>

                <div className="sidebar-title">
                    <h2>Messages</h2>
                    <span>✦</span>
                </div>

                {/* USER SEARCH */}
                <input
                    className="search-input"
                    type="text"
                    placeholder="Search people by username..."
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                />

                {searchQuery.trim().length >= 2 && (
                    <div className="user-search-results">
                        <h4>People</h4>

                        {searching && (
                            <p className="search-status">Searching...</p>
                        )}

                        {!searching && searchError && (
                            <p className="search-status">{searchError}</p>
                        )}

                        {!searching &&
                            !searchError &&
                            searchResults.length === 0 && (
                                <p className="search-status">
                                    No users found.
                                </p>
                            )}

                        {!searching && searchResults.map((user) => (
                            <div
                                className="search-user-item"
                                key={user.id}
                            >
                                <div className="conversation-avatar">
                                    {user.username.charAt(0).toUpperCase()}
                                </div>

                                <div className="search-user-details">
                                    <h3>{user.username}</h3>

                                    <button
                                        type="button"
                                        onClick={() => handleStartChat(user)}
                                        disabled={startingChatId !== null}
                                    >
                                        {startingChatId === user.id
                                            ? "Opening..."
                                            : chats.some(
                                                (chat) =>
                                                    chat.participantId === user.id
                                            )
                                                ? "Open Chat"
                                                : "Start Chat"}
                                    </button>
                                </div>
                            </div>
                        ))}
                    </div>
                )}

                {/* EXISTING CONVERSATIONS */}
                <div className="conversation-list">
                    <h4 className="conversation-section-title">
                        Your Conversations
                    </h4>

                    {loading && <p>Loading conversations...</p>}

                    {!loading && error && <p>{error}</p>}

                    {!loading && !error && chats.length === 0 && (
                        <p>No conversations yet. Search for someone to chat!</p>
                    )}

                    {chats.map((chat) => (
                        <div
                            key={chat.id}
                            className={`conversation-item ${
                                selectedChat?.id === chat.id ? "active" : ""
                            }`}
                            onClick={() => setSelectedChat(chat)}
                        >
                            <div className="conversation-avatar">
                                {chat.name.charAt(0).toUpperCase()}
                            </div>

                            <div className="conversation-details">
                                <div className="conversation-top">
                                    <h3>{chat.name}</h3>
                                    <span>{chat.time}</span>
                                </div>

                                <p>{chat.message}</p>
                            </div>
                        </div>
                    ))}
                </div>

                <div className="sidebar-footer">
                    <span>EaseChat</span>
                    <span>Connect. Communicate. Simply.</span>
                </div>

            </aside>

            {/* MAIN CHAT AREA */}
            <main className="chat-main">

                {selectedChat ? (
                    <>
                        <header className="chat-header">
                            <div className="header-user">
                                <div className="conversation-avatar">
                                    {selectedChat.name.charAt(0).toUpperCase()}
                                </div>

                                <div>
                                    <h3>{selectedChat.name}</h3>
                                    <span>
                                        {wsConnected
                                            ? "Live connection"
                                            : "Connecting..."}
                                    </span>
                                </div>
                            </div>

                            <div className="header-actions">
                                <span>⋮</span>
                            </div>
                        </header>

                        <section
                            className={`chat-messages ${
                                messages.length === 0 ? "empty-state" : ""
                            }`}
                        >
                            {messagesLoading ? (
                                <p className="chat-status">
                                    Loading messages...
                                </p>
                            ) : messages.length === 0 ? (
                                <div className="empty-chat">
                                    <div className="empty-chat-icon">✦</div>
                                    <h2>Your conversations, simplified.</h2>
                                    <p>
                                        Send your first message to {selectedChat.name}.
                                    </p>
                                </div>
                            ) : (
                                <div className="message-list">
                                    {messages.map((msg) => {
                                        const isOwnMessage =
                                            msg.senderUsername === currentUser;

                                        const hasTranslation =
                                            !isOwnMessage &&
                                            msg.translatedContent &&
                                            msg.translatedContent !== msg.content;

                                        const showingOriginal =
                                            Boolean(originalMessages[msg.id]);

                                        const displayedContent =
                                            isOwnMessage || !hasTranslation ||
                                            showingOriginal
                                                ? msg.content
                                                : msg.translatedContent;

                                        return (
                                            <div
                                                key={msg.id}
                                                className={`message-row ${
                                                    isOwnMessage
                                                        ? "own"
                                                        : "received"
                                                }`}
                                            >
                                                <div className="message-bubble">
                                                    <p>{displayedContent}</p>

                                                    {hasTranslation && (
                                                        <button
                                                            type="button"
                                                            className="translation-toggle"
                                                            onClick={() =>
                                                                toggleMessageLanguage(msg.id)
                                                            }
                                                        >
                                                            {showingOriginal
                                                                ? "Show translation"
                                                                : "Show original"}
                                                        </button>
                                                    )}

                                                    <span>
                                                        {formatTime(msg.sentAt)}
                                                    </span>
                                                </div>
                                            </div>
                                        );
                                    })}
                                </div>
                            )}
                        </section>

                        {/* MESSAGE COMPOSER */}
                        <form
                            className="message-input-area"
                            onSubmit={handleSendMessage}
                        >
                            <input
                                type="text"
                                placeholder="Write a message..."
                                value={message}
                                onChange={(e) => setMessage(e.target.value)}
                            />

                            <button
                                type="button"
                                onClick={handleCorrectMessage}
                                disabled={
                                    !message.trim() ||
                                    correcting ||
                                    sending
                                }
                                title="Improve message with AI"
                            >
                                {correcting ? "..." : "✨"}
                            </button>

                            <button
                                type="submit"
                                disabled={
                                    !message.trim() ||
                                    sending ||
                                    correcting ||
                                    !wsConnected
                                }
                            >
                                {sending ? "..." : "➤"}
                            </button>
                        </form>
                    </>
                ) : (
                    <section className="chat-messages empty-state">
                        <div className="empty-chat">
                            <div className="empty-chat-icon">✦</div>
                            <h2>Welcome to EaseChat</h2>
                            <p>
                                Search for someone by username to start connecting.
                            </p>
                        </div>
                    </section>
                )}

            </main>
        </div>
    );
}

export default Chat;
