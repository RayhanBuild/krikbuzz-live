
import { useState } from "react";
import askMatchService from "../services/askMatchService";

function useAskMatch(matchId) {
  const [answer, setAnswer] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const askQuestion = async (question) => {
    const trimmedQuestion = question.trim();

    if (!trimmedQuestion || !matchId || loading) {
      return;
    }

    try {
      setLoading(true);
      setError("");
      setAnswer("");

      const data = await askMatchService.askQuestion(
        matchId,
        trimmedQuestion
      );

      setAnswer(data.answer);
      return data;
    } catch (err) {
      console.error("Unable to ask match question:", err);

      setError(
        err.response?.data?.message ||
          "Unable to get an answer. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  return {
    answer,
    loading,
    error,
    askQuestion,
  };
}

export default useAskMatch;
