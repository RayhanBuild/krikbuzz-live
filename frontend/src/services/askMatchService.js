
import api from "./api";

const askMatchService = {
  askQuestion: async (matchId, question) => {
    const response = await api.post(
      `/matches/${matchId}/ask`,
      { question }
    );

    return response.data;
  },
};

export default askMatchService;
