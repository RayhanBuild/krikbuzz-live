
import { useCallback, useEffect, useState } from "react";
import matchService from "./services/matchService";
import predictionService from "./services/predictionService";
import "./App.css";

import { Routes, Route, Link } from "react-router-dom";
import Login from "./pages/Login";
import Signup from "./pages/Signup";
import { useAuth } from "./context/AuthContext";
import useLiveScore from "./hooks/useLiveScore";
import useLiveCommentary from "./hooks/useLiveCommentary";
import useLiveChat from "./hooks/useLiveChat";
import useAskMatch from "./hooks/useAskMatch";

function Dashboard() {
  const { user, isAuthenticated, logout } = useAuth();

  const isAdmin = isAuthenticated && user?.role === "ADMIN";
  const isFan = isAuthenticated && user?.role === "FAN";

  const [matches, setMatches] = useState([]);
  const [loadingMatches, setLoadingMatches] = useState(true);
  const [matchError, setMatchError] = useState("");

  const [selectedMatchId, setSelectedMatchId] = useState("");
  const [scoreboard, setScoreboard] = useState(null);
  const [loadingScoreboard, setLoadingScoreboard] = useState(false);
  const [scoreboardError, setScoreboardError] = useState("");

  // Simulation controls
  const [simulationLoading, setSimulationLoading] = useState(false);
  const [simulationMessage, setSimulationMessage] = useState("");
  const [simulationError, setSimulationError] = useState("");

  // Chat
  const [chatInput, setChatInput] = useState("");
  const [sendingChat, setSendingChat] = useState(false);
  const [chatSendError, setChatSendError] = useState("");

  // Ask Match
  const [askInput, setAskInput] = useState("");

  // Predictions and leaderboard
  const [selectedBucket, setSelectedBucket] = useState("");
  const [submittingPrediction, setSubmittingPrediction] = useState(false);
  const [predictionMessage, setPredictionMessage] = useState("");
  const [predictionError, setPredictionError] = useState("");
  const [hasPredicted, setHasPredicted] = useState(false);

  const [leaderboard, setLeaderboard] = useState([]);
  const [loadingLeaderboard, setLoadingLeaderboard] = useState(false);
  const [leaderboardError, setLeaderboardError] = useState("");

  const selectedMatch = matches.find(
    (match) => match.id === selectedMatchId
  );

  const simulationStatus =
    selectedMatch?.simulationStatus || "STOPPED";

  const normalizedSimulationStatus = simulationStatus.toUpperCase();

  const isFreshMatch =
    selectedMatch &&
    (selectedMatch.team1LegalBalls || 0) === 0 &&
    (selectedMatch.team2LegalBalls || 0) === 0 &&
    (selectedMatch.team1Runs || 0) === 0 &&
    (selectedMatch.team2Runs || 0) === 0 &&
    (selectedMatch.team1Wickets || 0) === 0 &&
    (selectedMatch.team2Wickets || 0) === 0;

  const canStartSimulation =
    isAdmin &&
    isFreshMatch &&
    normalizedSimulationStatus === "STOPPED";

  const canPauseSimulation =
    isAdmin && normalizedSimulationStatus === "RUNNING";

  const canResumeSimulation =
    isAdmin && normalizedSimulationStatus === "PAUSED";

  const canStopSimulation =
    isAdmin &&
    ["RUNNING", "PAUSED"].includes(normalizedSimulationStatus);

  // Refresh matches
  const refreshMatches = useCallback(async () => {
    try {
      const data = await matchService.getAllMatches();
      setMatches(data);
      setMatchError("");
      return data;
    } catch (error) {
      setMatchError(
        error.response?.data?.message || "Unable to load matches."
      );
      throw error;
    }
  }, []);

  // Fetch matches and periodically refresh simulation status
  useEffect(() => {
    let cancelled = false;

    const fetchMatches = async () => {
      try {
        const data = await matchService.getAllMatches();

        if (!cancelled) {
          setMatches(data);
          setMatchError("");
        }
      } catch (error) {
        if (!cancelled) {
          setMatchError(
            error.response?.data?.message || "Unable to load matches."
          );
        }
      } finally {
        if (!cancelled) {
          setLoadingMatches(false);
        }
      }
    };

    fetchMatches();

    const intervalId = setInterval(fetchMatches, 5000);

    return () => {
      cancelled = true;
      clearInterval(intervalId);
    };
  }, []);

  // Simulation action handler
  const handleSimulationAction = async (action) => {
    if (!selectedMatchId || !isAdmin || simulationLoading) {
      return;
    }

    const actions = {
      start: {
        method: matchService.startSimulation,
        message: "Simulation started successfully.",
      },
      pause: {
        method: matchService.pauseSimulation,
        message: "Simulation paused successfully.",
      },
      resume: {
        method: matchService.resumeSimulation,
        message: "Simulation resumed successfully.",
      },
      stop: {
        method: matchService.stopSimulation,
        message: "Simulation stopped successfully.",
      },
    };

    const selectedAction = actions[action];

    if (!selectedAction) {
      return;
    }

    try {
      setSimulationLoading(true);
      setSimulationMessage("");
      setSimulationError("");

      await selectedAction.method(selectedMatchId);

      setSimulationMessage(selectedAction.message);

      // Refresh match information
      await refreshMatches();

      // Refresh scoreboard
      try {
        const updatedScoreboard =
          await matchService.getScoreboard(selectedMatchId);

        setScoreboard(updatedScoreboard);
        setScoreboardError("");
      } catch (scoreError) {
        console.error("Unable to refresh scoreboard:", scoreError);
      }
    } catch (error) {
      console.error("Simulation action failed:", error);

      setSimulationError(
        error.response?.data?.detail ||
          error.response?.data?.message ||
          error.response?.data?.error ||
          error.message ||
          "Simulation action failed. Please try again."
      );
    } finally {
      setSimulationLoading(false);
    }
  };

  // Live score
  const handleBallReceived = useCallback(async (ball) => {
    if (ball.matchId !== selectedMatchId) {
      return;
    }

    try {
      const updatedScoreboard = await matchService.getScoreboard(
        ball.matchId
      );

      setScoreboard(updatedScoreboard);
      setScoreboardError("");
    } catch (error) {
      console.error("Unable to refresh live scoreboard:", error);

      setScoreboardError(
        error.response?.data?.message ||
          "Unable to refresh live scoreboard."
      );
    }
  }, [selectedMatchId]);

  useLiveScore(selectedMatchId, handleBallReceived);

  // Live commentary
  const {
    commentaries,
    loading: loadingCommentary,
    error: commentaryError,
  } = useLiveCommentary(selectedMatchId);

  // Live chat
  const {
    messages,
    loading: loadingChat,
    error: chatError,
    sendMessage,
  } = useLiveChat(selectedMatchId);

  // Ask Match
  const {
    answer,
    loading: askingMatch,
    error: askError,
    askQuestion,
  } = useAskMatch(selectedMatchId);

  // Fetch scoreboard when match changes
  useEffect(() => {
    if (!selectedMatchId) {
      setScoreboard(null);
      setScoreboardError("");
      return;
    }

    let cancelled = false;

    const fetchScoreboard = async () => {
      try {
        setLoadingScoreboard(true);
        setScoreboardError("");
        setScoreboard(null);

        const data = await matchService.getScoreboard(selectedMatchId);

        if (!cancelled) {
          setScoreboard(data);
        }
      } catch (error) {
        if (!cancelled) {
          setScoreboardError(
            error.response?.data?.message || "Unable to load scoreboard."
          );
        }
      } finally {
        if (!cancelled) {
          setLoadingScoreboard(false);
        }
      }
    };

    fetchScoreboard();

    return () => {
      cancelled = true;
    };
  }, [selectedMatchId]);

  // Fetch leaderboard whenever selected match changes
  useEffect(() => {
    if (!selectedMatchId) {
      setLeaderboard([]);
      setLeaderboardError("");
      setLoadingLeaderboard(false);
      return;
    }

    let cancelled = false;

    const fetchLeaderboard = async () => {
      try {
        setLoadingLeaderboard(true);
        setLeaderboardError("");

        const data = await predictionService.getLeaderboard(
          selectedMatchId
        );

        if (!cancelled) {
          setLeaderboard(data);
        }
      } catch (error) {
        if (!cancelled) {
          console.error("Unable to load leaderboard:", error);

          setLeaderboardError(
            error.response?.data?.message ||
              "Unable to load leaderboard."
          );
        }
      } finally {
        if (!cancelled) {
          setLoadingLeaderboard(false);
        }
      }
    };

    fetchLeaderboard();

    return () => {
      cancelled = true;
    };
  }, [selectedMatchId]);

  // Reset prediction state when match changes
  useEffect(() => {
    setSelectedBucket("");
    setPredictionMessage("");
    setPredictionError("");
    setHasPredicted(false);
  }, [selectedMatchId]);

  // Reset simulation messages when match changes
  useEffect(() => {
    setSimulationMessage("");
    setSimulationError("");
  }, [selectedMatchId]);

  // Determine active innings
  const team2HasStarted = scoreboard
    ? scoreboard.team2Score.legalBalls > 0 ||
      scoreboard.team2Score.runs > 0 ||
      scoreboard.team2Score.wickets > 0
    : false;

  const currentInnings = team2HasStarted ? 2 : 1;

  const currentLegalBalls = scoreboard
    ? currentInnings === 1
      ? scoreboard.team1Score.legalBalls
      : scoreboard.team2Score.legalBalls
    : 0;

  const nextOver = Math.floor(currentLegalBalls / 6) + 1;
  const overInProgress = currentLegalBalls % 6 !== 0;

  const predictionLocked =
    !selectedMatchId ||
    !scoreboard ||
    !isFan ||
    overInProgress ||
    hasPredicted ||
    submittingPrediction;

  // Submit prediction
  const handleSubmitPrediction = async () => {
    if (!selectedBucket || predictionLocked) {
      return;
    }

    try {
      setSubmittingPrediction(true);
      setPredictionError("");
      setPredictionMessage("");

      await predictionService.submitPrediction(selectedMatchId, {
        innings: currentInnings,
        over: nextOver,
        bucket: selectedBucket,
      });

      setHasPredicted(true);
      setPredictionMessage(
        `Your prediction for innings ${currentInnings}, over ${nextOver} was submitted successfully!`
      );
      setSelectedBucket("");

      const updatedLeaderboard =
        await predictionService.getLeaderboard(selectedMatchId);

      setLeaderboard(updatedLeaderboard);
      setLeaderboardError("");
    } catch (error) {
      console.error("Unable to submit prediction:", error);

      const message =
        error.response?.data?.detail ||
        error.response?.data?.message ||
        "Unable to submit prediction. Please try again.";

      setPredictionError(message);

      try {
        const updatedLeaderboard =
          await predictionService.getLeaderboard(selectedMatchId);

        setLeaderboard(updatedLeaderboard);
      } catch (leaderboardFetchError) {
        console.error(
          "Unable to refresh leaderboard:",
          leaderboardFetchError
        );
      }
    } finally {
      setSubmittingPrediction(false);
    }
  };

  // Send chat message
  const handleSendChat = async () => {
    if (!isAuthenticated) {
      setChatSendError("Please log in to send messages.");
      return;
    }

    if (!chatInput.trim() || sendingChat || !selectedMatchId) {
      return;
    }

    try {
      setSendingChat(true);
      setChatSendError("");

      await sendMessage(chatInput);
      setChatInput("");
    } catch (error) {
      console.error("Unable to send chat message:", error);

      setChatSendError(
        error.response?.data?.message ||
          "Unable to send message. Please try again."
      );
    } finally {
      setSendingChat(false);
    }
  };

  // Ask Match
  const handleAskMatch = async () => {
    if (!askInput.trim() || askingMatch || !selectedMatchId) {
      return;
    }

    if (!isAuthenticated) {
      return;
    }

    await askQuestion(askInput);
    setAskInput("");
  };

  const handleLogout = () => {
    logout();
    setChatInput("");
    setChatSendError("");
    setAskInput("");
    setSelectedBucket("");
    setPredictionMessage("");
    setPredictionError("");
    setHasPredicted(false);
  };

  return (
    <div className="app">
      <header className="navbar">
        <Link className="brand" to="/">
          <span className="brand-icon">K</span>
          <span>
            Krikbuzz <span className="brand-light">Live</span>
          </span>
        </Link>

        <nav className="nav-links">
          <a className="active" href="#match">Matches</a>
          <a href="#predictions">Predictions</a>
          <a href="#leaderboard">Leaderboard</a>
        </nav>

        <div className="profile">
          {isAuthenticated ? (
            <>
              <span className="avatar">
                {user.name?.charAt(0).toUpperCase() || "F"}
              </span>

              <span>{user.name}</span>

              <button type="button" onClick={handleLogout}>
                Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login">Login</Link>
              <Link to="/signup">Sign Up</Link>
            </>
          )}
        </div>
      </header>

      <main className="container">

        {/* Match Selection */}
        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">SELECT YOUR MATCH</p>
              <h2>Available Matches</h2>
            </div>

            <span className="points-badge">
              {loadingMatches ? "Loading..." : `${matches.length} MATCHES`}
            </span>
          </div>

          {loadingMatches && (
            <p className="panel-description">
              Loading matches from backend...
            </p>
          )}

          {matchError && (
            <p className="panel-description">{matchError}</p>
          )}

          {!loadingMatches && !matchError && matches.length === 0 && (
            <p className="panel-description">No matches available.</p>
          )}

          {!loadingMatches && matches.length > 0 && (
            <select
              className="match-select"
              value={selectedMatchId}
              onChange={(e) => setSelectedMatchId(e.target.value)}
            >
              <option value="">-- Select a match --</option>

              {matches.map((match) => (
                <option key={match.id} value={match.id}>
                  {match.team1} vs {match.team2} ({match.status})
                </option>
              ))}
            </select>
          )}
        </section>

        {/* ADMIN Simulation Controls */}
        {isAdmin && (
          <section className="panel simulation-panel">
            <div className="panel-heading">
              <div>
                <p className="eyebrow">ADMIN CONTROL CENTER</p>
                <h2>Match Simulation</h2>
              </div>

              <span
                className={
                  normalizedSimulationStatus === "RUNNING"
                    ? "live-pill"
                    : "points-badge"
                }
              >
                {normalizedSimulationStatus}
              </span>
            </div>

            {!selectedMatchId && (
              <p className="panel-description">
                Select a match to manage its simulation.
              </p>
            )}

            {selectedMatchId && (
              <>
                <p className="panel-description">
                  Control automatic ball generation for{" "}
                  <strong>
                    {selectedMatch?.team1} vs {selectedMatch?.team2}
                  </strong>.
                </p>

                <div className="simulation-buttons">
                  <button
                    type="button"
                    onClick={() => handleSimulationAction("start")}
                    disabled={!canStartSimulation || simulationLoading}
                  >
                    {simulationLoading ? "Please wait..." : "▶ Start"}
                  </button>

                  <button
                    type="button"
                    onClick={() => handleSimulationAction("pause")}
                    disabled={!canPauseSimulation || simulationLoading}
                  >
                    ⏸ Pause
                  </button>

                  <button
                    type="button"
                    onClick={() => handleSimulationAction("resume")}
                    disabled={!canResumeSimulation || simulationLoading}
                  >
                    ↻ Resume
                  </button>

                  <button
                    type="button"
                    onClick={() => handleSimulationAction("stop")}
                    disabled={!canStopSimulation || simulationLoading}
                  >
                    ■ Stop
                  </button>
                </div>

                {normalizedSimulationStatus === "STOPPED" &&
                  !isFreshMatch && (
                    <p className="helper-text">
                      This match already has deliveries. Start is available
                      only for a fresh match.
                    </p>
                  )}

                {simulationMessage && (
                  <p className="helper-text">{simulationMessage}</p>
                )}

                {simulationError && (
                  <p className="helper-text">{simulationError}</p>
                )}
              </>
            )}
          </section>
        )}

        {/* Match Heading */}
        <section className="match-heading" id="match">
          <div>
            <p className="eyebrow">LIVE CRICKET</p>

            <h1>
              {scoreboard
                ? `${scoreboard.team1} vs ${scoreboard.team2}`
                : "Krikbuzz Live"}
            </h1>

            <p className="match-subtitle">
              {scoreboard
                ? scoreboard.venue
                : "Select a match to view its scoreboard"}
            </p>
          </div>

          {scoreboard && (
            <span className="live-pill">
              <span />
              {scoreboard.status}
            </span>
          )}
        </section>

        {/* Scoreboard */}
        {loadingScoreboard && (
          <section className="panel">
            <p className="panel-description">Loading scoreboard...</p>
          </section>
        )}

        {scoreboardError && (
          <section className="panel">
            <p className="panel-description">{scoreboardError}</p>
          </section>
        )}

        {scoreboard && (
          <>
            <section className="scoreboard">
              <div className="team-score">
                <div className="team-name">
                  <span>{scoreboard.team1}</span>
                </div>

                <div className="score">
                  {scoreboard.team1Score.runs}
                  <span>/{scoreboard.team1Score.wickets}</span>
                </div>

                <p>{scoreboard.team1Score.overs} Overs</p>
              </div>

              <div className="score-divider">
                <span>VS</span>
              </div>

              <div className="team-score">
                <div className="team-name">
                  <span>{scoreboard.team2}</span>
                </div>

                {scoreboard.team2Score.legalBalls === 0 &&
                scoreboard.team2Score.runs === 0 &&
                scoreboard.team2Score.wickets === 0 ? (
                  <div className="score waiting">Yet to bat</div>
                ) : (
                  <div className="score">
                    {scoreboard.team2Score.runs}
                    <span>/{scoreboard.team2Score.wickets}</span>
                  </div>
                )}

                <p>{scoreboard.team2Score.overs} Overs</p>
              </div>

              <div className="match-info">
                <div>
                  <span>{scoreboard.team1} RR</span>
                  <strong>
                    {scoreboard.team1Score.runRate.toFixed(2)}
                  </strong>
                </div>

                <div>
                  <span>{scoreboard.team2} RR</span>
                  <strong>
                    {scoreboard.team2Score.runRate.toFixed(2)}
                  </strong>
                </div>
              </div>
            </section>

            <section className="innings-strip">
              <span>{scoreboard.team1} SCORE</span>

              <span>
                Run Rate:{" "}
                <strong>
                  {scoreboard.team1Score.runRate.toFixed(2)}
                </strong>
              </span>

              <span>
                Status: <strong>{scoreboard.status}</strong>
              </span>
            </section>
          </>
        )}

        <div className="dashboard-grid">

          {/* Live Commentary */}
          <section className="panel commentary-panel">
            <div className="panel-heading">
              <div>
                <p className="eyebrow">BALL BY BALL</p>
                <h2>Live Commentary</h2>
              </div>

              <span className="live-text">● LIVE</span>
            </div>

            {loadingCommentary && (
              <p className="panel-description">Loading commentary...</p>
            )}

            {commentaryError && (
              <p className="panel-description">{commentaryError}</p>
            )}

            {!selectedMatchId && (
              <p className="panel-description">
                Select a match to view commentary.
              </p>
            )}

            {selectedMatchId &&
              !loadingCommentary &&
              !commentaryError &&
              commentaries.length === 0 && (
                <p className="panel-description">
                  No commentary available yet. Waiting for the next delivery.
                </p>
              )}

            <div className="delivery-list">
              {[...commentaries].reverse().map((commentary) => (
                <article className="delivery" key={commentary.seq}>
                  <span className="over-number">
                    {commentary.overNumber}.{commentary.ballNumber}
                  </span>

                  <div className="delivery-content">
                    <div className="delivery-top">
                      <strong>
                        {commentary.type || "COMMENTARY"}
                      </strong>

                      <span
                        className={`run-label ${
                          (commentary.type || "commentary").toLowerCase()
                        }`}
                      >
                        {commentary.type || "UPDATE"}
                      </span>
                    </div>

                    <p>{commentary.text}</p>

                    <span className="bowler">
                      Innings {commentary.innings}
                    </span>
                  </div>
                </article>
              ))}
            </div>
          </section>

          <div className="right-column">

            {/* Predictions */}
            <section className="panel" id="predictions">
              <div className="panel-heading">
                <div>
                  <p className="eyebrow">MAKE YOUR CALL</p>
                  <h2>Over Prediction</h2>
                </div>

                <span className="points-badge">+10 PTS</span>
              </div>

              {!selectedMatchId && (
                <p className="panel-description">
                  Select a match to make your prediction.
                </p>
              )}

              {scoreboard && (
                <>
                  <p className="panel-description">
                    Predict the runs scored in the next eligible over.
                  </p>

                  <p className="helper-text">
                    Innings: {currentInnings} | Over: {nextOver}
                  </p>

                  {overInProgress && (
                    <p className="helper-text">
                      This over has already started. Predictions are locked.
                    </p>
                  )}

                  {!isAuthenticated && (
                    <p className="helper-text">
                      Please log in to submit a prediction.
                    </p>
                  )}

                  {isAuthenticated && !isFan && (
                    <p className="helper-text">
                      Only FAN accounts can submit predictions.
                    </p>
                  )}

                  {hasPredicted && (
                    <p className="helper-text">
                      You have already submitted a prediction for this over.
                    </p>
                  )}

                  <div className="prediction-options">
                    {["0-5", "6-10", "11+"].map((bucket) => (
                      <button
                        type="button"
                        key={bucket}
                        className={
                          selectedBucket === bucket ? "selected" : ""
                        }
                        onClick={() => setSelectedBucket(bucket)}
                        disabled={predictionLocked}
                      >
                        {bucket === "0-5" ? "0–5" : bucket}
                      </button>
                    ))}
                  </div>

                  <button
                    type="button"
                    onClick={handleSubmitPrediction}
                    disabled={!selectedBucket || predictionLocked}
                  >
                    {submittingPrediction
                      ? "Submitting..."
                      : "Submit Prediction"}
                  </button>

                  {predictionMessage && (
                    <p className="helper-text">{predictionMessage}</p>
                  )}

                  {predictionError && (
                    <p className="helper-text">{predictionError}</p>
                  )}

                  <p className="helper-text">
                    Predictions lock when the over begins. One prediction per
                    user per over.
                  </p>
                </>
              )}
            </section>

            {/* Leaderboard */}
            <section className="panel" id="leaderboard">
              <div className="panel-heading">
                <div>
                  <p className="eyebrow">TOP FANS</p>
                  <h2>Leaderboard</h2>
                </div>

                <span className="trophy">🏆</span>
              </div>

              {!selectedMatchId && (
                <p className="panel-description">
                  Select a match to view its leaderboard.
                </p>
              )}

              {loadingLeaderboard && (
                <p className="panel-description">
                  Loading leaderboard...
                </p>
              )}

              {leaderboardError && (
                <p className="panel-description">
                  {leaderboardError}
                </p>
              )}

              {selectedMatchId &&
                !loadingLeaderboard &&
                !leaderboardError &&
                leaderboard.length === 0 && (
                  <p className="panel-description">
                    No predictions have been submitted yet.
                  </p>
                )}

              <div className="leaderboard-list">
                {leaderboard.map((player) => (
                  <div className="leader-row" key={player.userId}>
                    <span className="rank">{player.rank}</span>
                    <span className="player-name">{player.userName}</span>
                    <strong>{player.totalPoints} pts</strong>
                  </div>
                ))}
              </div>
            </section>

            {/* Live Fan Chat */}
            <section className="panel chat-panel">
              <div className="panel-heading">
                <div>
                  <p className="eyebrow">FAN ZONE</p>
                  <h2>Match Chat</h2>
                </div>

                <span className="online-label">● LIVE CHAT</span>
              </div>

              {!selectedMatchId && (
                <p className="panel-description">
                  Select a match to join the conversation.
                </p>
              )}

              {loadingChat && (
                <p className="panel-description">
                  Loading chat messages...
                </p>
              )}

              {chatError && (
                <p className="panel-description">{chatError}</p>
              )}

              {selectedMatchId &&
                !loadingChat &&
                !chatError &&
                messages.length === 0 && (
                  <p className="panel-description">
                    No messages yet. Start the conversation!
                  </p>
                )}

              <div className="chat-messages">
                {messages.map((message) => (
                  <div className="chat-message" key={message.id}>
                    <span className="chat-avatar">
                      {message.userName?.charAt(0).toUpperCase() || "F"}
                    </span>

                    <div>
                      <strong>{message.userName}</strong>
                      <p>{message.message}</p>

                      <span className="helper-text">
                        {message.createdAt
                          ? new Date(message.createdAt).toLocaleTimeString()
                          : ""}
                      </span>
                    </div>
                  </div>
                ))}
              </div>

              <div className="chat-input">
                <input
                  type="text"
                  placeholder={
                    isAuthenticated
                      ? "Join the conversation..."
                      : "Login to join the conversation..."
                  }
                  value={chatInput}
                  onChange={(e) => setChatInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") handleSendChat();
                  }}
                  disabled={
                    !isAuthenticated ||
                    !selectedMatchId ||
                    sendingChat
                  }
                  maxLength={500}
                />

                <button
                  type="button"
                  onClick={handleSendChat}
                  disabled={
                    !isAuthenticated ||
                    !selectedMatchId ||
                    !chatInput.trim() ||
                    sendingChat
                  }
                >
                  {sendingChat ? "Sending..." : "Send"}
                </button>
              </div>

              {chatSendError && (
                <p className="helper-text">{chatSendError}</p>
              )}

              {!isAuthenticated && (
                <p className="helper-text">
                  Please log in with a FAN account to send messages.
                </p>
              )}
            </section>

            {/* Ask Match */}
            <section className="panel ai-panel">
              <div className="ai-heading">
                <span className="ai-icon">✦</span>

                <div>
                  <p className="eyebrow">AI MATCH ASSISTANT</p>
                  <h2>Ask Match</h2>
                </div>
              </div>

              <p className="panel-description">
                Ask questions about the match and get answers based on match data.
              </p>

              <div className="chat-input">
                <input
                  type="text"
                  placeholder="Who is the top scorer?"
                  value={askInput}
                  onChange={(e) => setAskInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") handleAskMatch();
                  }}
                  disabled={!isAuthenticated || !selectedMatchId || askingMatch}
                  maxLength={500}
                />

                <button
                  type="button"
                  onClick={handleAskMatch}
                  disabled={
                    !isAuthenticated ||
                    !selectedMatchId ||
                    !askInput.trim() ||
                    askingMatch
                  }
                >
                  {askingMatch ? "Asking..." : "Ask"}
                </button>
              </div>

              {!isAuthenticated && (
                <p className="helper-text">
                  Please log in with a FAN account to ask questions.
                </p>
              )}

              {!selectedMatchId && (
                <p className="helper-text">
                  Select a match before asking a question.
                </p>
              )}

              {askError && (
                <p className="helper-text">{askError}</p>
              )}

              {answer && (
                <div className="ask-answer">
                  <strong>Match Assistant</strong>
                  <p>{answer}</p>
                </div>
              )}

              {askingMatch && (
                <p className="helper-text">
                  Analyzing match data...
                </p>
              )}
            </section>

          </div>
        </div>

        <footer className="footer">
          <span>© 2026 Krikbuzz Live</span>
          <span>Every ball. Every moment. Live.</span>
        </footer>
      </main>
    </div>
  );
}

function App() {
  return (
    <Routes>
      <Route path="/" element={<Dashboard />} />
      <Route path="/login" element={<Login />} />
      <Route path="/signup" element={<Signup />} />
    </Routes>
  );
}

export default App;
