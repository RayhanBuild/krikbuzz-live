
import api from "./api";

const commentaryService = {
  getCommentary: async (matchId) => {
    const response = await api.get(
      `/matches/${matchId}/commentary`
    );

    return response.data;
  },

  getCommentarySince: async (matchId, since) => {
    const response = await api.get(
      `/matches/${matchId}/commentary`,
      {
        params: { since },
      }
    );

    return response.data;
  },
};

export default commentaryService;
