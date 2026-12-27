
import api from "./api";

const predictionService = {
  submitPrediction: async (matchId, prediction) => {
    const response = await api.post(
      `/matches/${matchId}/predictions`,
      prediction
    );

    return response.data;
  },

  getLeaderboard: async (matchId) => {
    const response = await api.get(
      `/matches/${matchId}/leaderboard`
    );

    return response.data;
  },
};

export default predictionService;
