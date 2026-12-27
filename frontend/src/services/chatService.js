
import api from "./api";

const chatService = {
  // Fetch existing messages for a match
  getMessages: async (matchId) => {
    const response = await api.get(
      `/matches/${matchId}/chat`
    );

    return response.data;
  },

  // Send a new chat message
  sendMessage: async (matchId, message) => {
    const response = await api.post(
      `/matches/${matchId}/chat`,
      {
        message,
      }
    );

    return response.data;
  },
};

export default chatService;
