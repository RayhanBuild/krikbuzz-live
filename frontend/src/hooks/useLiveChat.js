
import { useEffect, useRef, useState } from "react";
import chatService from "../services/chatService";

function useLiveChat(matchId) {
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const socketRef = useRef(null);

  useEffect(() => {
    if (!matchId) {
      setMessages([]);
      setLoading(false);
      setError("");
      return;
    }

    let cancelled = false;
    let socket = null;

    setMessages([]);
    setLoading(true);
    setError("");

    // Add messages without duplicates
    const addMessage = (newMessage) => {
      if (!newMessage || !newMessage.id || cancelled) {
        return;
      }

      setMessages((previous) => {
        const exists = previous.some(
          (message) => message.id === newMessage.id
        );

        if (exists) return previous;

        return [...previous, newMessage].slice(-100);
      });
    };

    // Build the WebSocket URL for local or production.
    const apiUrl = import.meta.env.VITE_API_URL;

    const wsBase =
      import.meta.env.VITE_WS_URL ||
      (apiUrl
        ? apiUrl.replace(/^http/, "ws").replace(/\/api\/?$/, "")
        : "ws://localhost:8080");

    // Connect to chat WebSocket
    socket = new WebSocket(
      `${wsBase}/ws/chat?matchId=${encodeURIComponent(matchId)}`
    );

    socketRef.current = socket;

    socket.onopen = () => {
      console.log("Chat WebSocket connected:", matchId);
    };

    socket.onmessage = (event) => {
      try {
        const message = JSON.parse(event.data);
        addMessage(message);
      } catch (err) {
        console.error("Error processing chat message:", err);
      }
    };

    socket.onerror = (err) => {
      console.error("Chat WebSocket error:", err);
    };

    socket.onclose = () => {
      console.log("Chat WebSocket disconnected:", matchId);
    };

    // Load previous chat messages
    const loadMessages = async () => {
      try {
        const data = await chatService.getMessages(matchId);

        if (cancelled) return;

        data.forEach(addMessage);
      } catch (err) {
        if (!cancelled) {
          console.error("Unable to load chat messages:", err);

          setError(
            err.response?.data?.message ||
              "Unable to load chat messages. Please log in."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadMessages();

    return () => {
      cancelled = true;

      if (socket) {
        socket.close();
      }

      if (socketRef.current === socket) {
        socketRef.current = null;
      }
    };
  }, [matchId]);

  // Send message through REST API
  const sendMessage = async (message) => {
    const trimmedMessage = message.trim();

    if (!trimmedMessage || !matchId) {
      return;
    }

    return chatService.sendMessage(matchId, trimmedMessage);
  };

  return {
    messages,
    loading,
    error,
    sendMessage,
  };
}

export default useLiveChat;
