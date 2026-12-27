
import { useEffect, useRef } from "react";
import matchService from "../services/matchService";

function useLiveScore(matchId, onBallReceived) {
  const socketRef = useRef(null);
  const lastSeqRef = useRef(0);

  useEffect(() => {
    if (!matchId) return;

    let cancelled = false;

    const connect = async () => {
      try {
        // Get the latest ball sequence before connecting.
        const latestSeq = await matchService.getLatestSequence(matchId);

        if (cancelled) return;

        lastSeqRef.current = latestSeq;

        const socket = new WebSocket(
          `ws://localhost:8080/ws?matchId=${matchId}&since=${latestSeq}`
        );

        socketRef.current = socket;

        socket.onopen = () => {
          console.log("Live score WebSocket connected:", matchId);
        };

        socket.onmessage = (event) => {
          try {
            const ball = JSON.parse(event.data);

            if (ball.type !== "ball") return;

            if (ball.seq <= lastSeqRef.current) return;

            lastSeqRef.current = ball.seq;

            onBallReceived(ball);
          } catch (error) {
            console.error("Error processing live score:", error);
          }
        };

        socket.onerror = (error) => {
          console.error("Live score WebSocket error:", error);
        };

        socket.onclose = () => {
          console.log("Live score WebSocket disconnected:", matchId);
        };
      } catch (error) {
        if (!cancelled) {
          console.error("Unable to initialize live score:", error);
        }
      }
    };

    connect();

    return () => {
      cancelled = true;

      if (socketRef.current) {
        socketRef.current.close();
        socketRef.current = null;
      }
    };
  }, [matchId, onBallReceived]);
}

export default useLiveScore;
