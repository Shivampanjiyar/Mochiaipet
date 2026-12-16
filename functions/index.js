const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

const geminiApiKey = defineSecret("GEMINI_API_KEY");
const maxMessageLength = 2000;
const maxHistoryLength = 12;

exports.mochiChat = onCall(
  {
    region: "us-central1",
    enforceAppCheck: true,
    maxInstances: 2,
    secrets: [geminiApiKey],
  },
  async (request) => {
    const history = request.data?.history;
    if (!Array.isArray(history) || history.length === 0 || history.length > maxHistoryLength) {
      throw new HttpsError("invalid-argument", "Send up to 12 recent chat messages.");
    }

    const contents = history.map((entry) => {
      const role = entry?.role;
      const text = typeof entry?.text === "string" ? entry.text.trim() : "";
      if (!["user", "model"].includes(role) || text.length === 0 || text.length > maxMessageLength) {
        throw new HttpsError("invalid-argument", "A chat message is invalid or too long.");
      }
      return { role, parts: [{ text }] };
    });

    if (contents[contents.length - 1].role !== "user") {
      throw new HttpsError("invalid-argument", "The latest chat message must be from the user.");
    }

    let response;
    try {
      response = await fetch(
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "x-goog-api-key": geminiApiKey.value(),
          },
          body: JSON.stringify({
            systemInstruction: {
              parts: [{
                text: "You are Mochi, a friendly and playful virtual cat. Answer helpfully and warmly, " +
                  "matching the user's language. Keep replies concise. Do not claim to be a real animal " +
                  "or a professional advisor.",
              }],
            },
            contents,
            generationConfig: { maxOutputTokens: 512 },
          }),
        }
      );
    } catch (error) {
      console.error("Gemini request failed to connect.", error);
      throw new HttpsError("unavailable", "Mochi couldn't reach the AI. Please try again.");
    }

    if (!response.ok) {
      console.error(`Gemini request returned HTTP ${response.status}.`);
      throw new HttpsError("unavailable", "Mochi couldn't get an AI reply. Please try again.");
    }

    const result = await response.json();
    const reply = result.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();
    if (!reply) {
      throw new HttpsError("unavailable", "Mochi received an empty reply. Please try again.");
    }

    return { reply };
  }
);
