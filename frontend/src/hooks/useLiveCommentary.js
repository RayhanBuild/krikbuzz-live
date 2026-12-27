
import { useEffect, useRef, useState } from "react";
import commentaryService from "../services/commentaryService";

function useLiveCommentary(matchId) {
  const [commentaries, setCommentaries] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const lastSeqRef = useRef(0);

  useEffect(() => {
    if (!matchId) {
      setCommentaries([]);
      setLoading(false);
      setError("");
      lastSeqRef.current = 0;
      return;
    }

    let cancelled = false;
    let socket = null;

    setCommentaries([]);
    setLoading(true);
    setError("");
    lastSeqRef.current = 0;

    // Add commentary while preventing duplicate sequence numbers
    const addCommentary = (newCommentary) => {
      if (!newCommentary || typeof newCommentary.seq !== "number") {
        return;
      }

      if (cancelled) return;

      setCommentaries((previous) => {
        const exists = previous.some(
          (item) => item.seq === newCommentary.seq
        );

        if (exists) return previous;

        return [...previous, newCommentary]
          .sort((a, b) => a.seq - b.seq)
          .slice(-50);
      });

      lastSeqRef.current = Math.max(
        lastSeqRef.current,
        newCommentary.seq
      );
    };

    // Build the WebSocket URL for local or production.
    const apiUrl = import.meta.env.VITE_API_URL;

    const wsBase =
      import.meta.env.VITE_WS_URL ||
      (apiUrl
        ? apiUrl.replace(/^http/, "ws").replace(/\/api\/?$/, "")
        : "ws://localhost:8080");

    // Connect first so new events aren't missed during initial loading
    socket = new WebSocket(
      `${wsBase}/ws/commentary?matchId=${encodeURIComponent(matchId)}`
    );

    socket.onopen = () => {
      console.log("Commentary WebSocket connected:", matchId);
    };

    socket.onmessage = (event) => {
      try {
        const commentary = JSON.parse(event.data);
        addCommentary(commentary);
      } catch (err) {
        console.error("Error processing commentary:", err);
      }
    };

    socket.onerror = (err) => {
      console.error("Commentary WebSocket error:", err);
    };

    socket.onclose = () => {
      console.log("Commentary WebSocket disconnected:", matchId);
    };

    // Load existing commentary from REST API
    const loadCommentary = async () => {
      try {
        const data = await commentaryService.getCommentary(matchId);

        if (cancelled) return;

        data.forEach(addCommentary);
      } catch (err) {
        if (!cancelled) {
          console.error("Unable to load commentary:", err);
          setError(
            err.response?.data?.message ||
              "Unable to load match commentary."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadCommentary();

    return () => {
      cancelled = true;

      if (socket) {
        socket.close();
      }
    };
  }, [matchId]);

  return {
    commentaries,
    loading,
    error,
  };
}

export default useLiveCommentary;
