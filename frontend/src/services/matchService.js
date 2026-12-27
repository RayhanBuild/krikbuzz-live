
import api from "./api";

const matchService = {
  getAllMatches: async () => {
    const response = await api.get("/matches");
    return response.data;
  },

  getScoreboard: async (matchId) => {
    const response = await api.get(`/matches/${matchId}/scoreboard`);
    return response.data;
  },

  getLatestSequence: async (matchId) => {
    const response = await api.get(
      `/matches/${matchId}/latest-sequence`
    );
    return response.data;
  },

  startSimulation: async (matchId) => {
    const response = await api.post(
      `/matches/${matchId}/simulation/start`
    );
    return response.data;
  },

  pauseSimulation: async (matchId) => {
    const response = await api.post(
      `/matches/${matchId}/simulation/pause`
    );
    return response.data;
  },

  resumeSimulation: async (matchId) => {
    const response = await api.post(
      `/matches/${matchId}/simulation/resume`
    );
    return response.data;
  },

  stopSimulation: async (matchId) => {
    const response = await api.post(
      `/matches/${matchId}/simulation/stop`
    );
    return response.data;
  },
};

export default matchService;
