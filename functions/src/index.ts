import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { initializeApp } from 'firebase-admin/app';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';
import * as logger from 'firebase-functions/logger';
import { GoogleGenAI } from '@google/genai';

// Initialize Firebase Admin
initializeApp();
const db = getFirestore();

// Model configuration - Gemini 3.8 Flash with fallback to 3.1 Pro Preview, then 2.5 Flash
const GEMINI_3_MODEL = 'gemini-3.8-flash';
const GEMINI_3_FALLBACK_MODEL = 'gemini-3.1-pro-preview';
const GEMINI_2_MODEL = 'gemini-2.5-flash';
const USE_GEMINI_3 = process.env.USE_GEMINI_3 !== 'false'; // Enable by default, set USE_GEMINI_3=false to use 2.5

// Initialize the new Google GenAI SDK with Vertex AI backend
const projectId = process.env.GCLOUD_PROJECT || 'cough-f9960';

// Gemini 3 requires global location, Gemini 2.5 uses us-central1
const genAI_Global = new GoogleGenAI({
  vertexai: true,
  project: projectId,
  location: 'global',
});

const genAI_Regional = new GoogleGenAI({
  vertexai: true,
  project: projectId,
  location: 'us-central1',
});

const systemInstruction = 'You are a medical cough detector. Your PRIMARY job is to distinguish between ACTUAL COUGHS and other sounds. A cough is an explosive expulsion from lungs with a distinct sound. Speech, talking, singing, humming, breathing, or other vocalizations are NOT coughs. If unsure, report "no cough detected". NEVER analyze speech as a cough.';

// Languages the apps are translated into. English is the default: a request without `language`
// (every app version before localization) or with an unsupported one gets exactly the English
// output it always got.
const LANGUAGES = {
  es: 'Latin American Spanish',
  pt: 'Brazilian Portuguese',
  vi: 'Vietnamese',
  ru: 'Russian',
  hi: 'Hindi (Devanagari script, with Western digits 0-9)',
} as const;
type Language = keyof typeof LANGUAGES;

function normalizeLanguage(value: unknown): Language | undefined {
  if (typeof value !== 'string') return undefined;
  const code = value.trim().toLowerCase().split(/[-_]/)[0];
  return code in LANGUAGES ? (code as Language) : undefined;
}

// Fixed text this function writes itself (not the model). `en` is the original wording.
interface ServerStrings {
  tooShort: string; recordLonger: string; tooBrief: string; minimumLength: string;
  noCough: string; recordClear: string; noPattern: string; noCoughInRecording: string;
  seconds: (n: string) => string; durationLabel: (n: string) => string;
  causes: Record<'postViral' | 'allergies' | 'gerd' | 'cold' | 'bronchitis' | 'sinusitis' | 'various' | 'environment', [string, string]>;
  unableCharacteristics: string; management: [string, string, string];
  unablePattern: string; singleRecording: string; incomplete: string; tryAgain: string;
}

const STRINGS: Record<'en' | Language, ServerStrings> = {
  en: {
    tooShort: 'Recording too short', recordLonger: 'Please record a longer cough sound',
    tooBrief: 'Recording too brief to analyze', minimumLength: 'Minimum 0.5 seconds needed for analysis',
    noCough: 'No cough detected', recordClear: 'Please record a clear cough sound for analysis',
    noPattern: 'No cough pattern detected', noCoughInRecording: 'No cough detected in this recording',
    seconds: (n) => `${n} seconds`, durationLabel: (n) => `Duration: ${n} seconds`,
    causes: {
      postViral: ['Post-viral Cough', 'Common after respiratory infections'],
      allergies: ['Allergies', 'Environmental triggers may be present'],
      gerd: ['GERD', 'Acid reflux can cause chronic dry cough'],
      cold: ['Common Cold', 'Most frequent cause of acute cough'],
      bronchitis: ['Bronchitis', 'Inflammation of bronchial tubes'],
      sinusitis: ['Sinusitis', 'Post-nasal drip causing cough'],
      various: ['Various Conditions', 'Unable to determine specific cause from recording'],
      environment: ['Environmental Factors', 'Consider air quality and allergens'],
    },
    unableCharacteristics: 'Unable to determine specific characteristics',
    management: [
      'Recording quality may affect analysis accuracy',
      'Quiet environments are generally preferred for audio clarity',
      'Healthcare consultation is commonly advised for persistent symptoms',
    ],
    unablePattern: 'Unable to analyze pattern clearly', singleRecording: 'Single recording',
    incomplete: 'Analysis was incomplete', tryAgain: 'Try recording again for better results',
  },
  es: {
    tooShort: 'Grabación demasiado corta', recordLonger: 'Graba un sonido de tos más largo',
    tooBrief: 'Grabación demasiado breve para analizarla', minimumLength: 'Se necesitan al menos 0.5 segundos para el análisis',
    noCough: 'No se detectó tos', recordClear: 'Graba un sonido de tos claro para analizarlo',
    noPattern: 'No se detectó un patrón de tos', noCoughInRecording: 'No se detectó tos en esta grabación',
    seconds: (n) => `${n} segundos`, durationLabel: (n) => `Duración: ${n} segundos`,
    causes: {
      postViral: ['Tos posviral', 'Común después de infecciones respiratorias'],
      allergies: ['Alergias', 'Puede haber desencadenantes ambientales'],
      gerd: ['Reflujo gastroesofágico (ERGE)', 'El reflujo ácido puede causar tos seca crónica'],
      cold: ['Resfriado común', 'La causa más frecuente de tos aguda'],
      bronchitis: ['Bronquitis', 'Inflamación de los bronquios'],
      sinusitis: ['Sinusitis', 'Goteo posnasal que provoca tos'],
      various: ['Diversas causas', 'No se pudo determinar una causa específica a partir de la grabación'],
      environment: ['Factores ambientales', 'Considera la calidad del aire y los alérgenos'],
    },
    unableCharacteristics: 'No se pudieron determinar características específicas',
    management: [
      'La calidad de la grabación puede afectar la precisión del análisis',
      'En general se prefieren ambientes silenciosos para que el audio sea claro',
      'Suele recomendarse consultar a un profesional de la salud si los síntomas persisten',
    ],
    unablePattern: 'No se pudo analizar el patrón con claridad', singleRecording: 'Una sola grabación',
    incomplete: 'El análisis quedó incompleto', tryAgain: 'Vuelve a grabar para obtener mejores resultados',
  },
  pt: {
    tooShort: 'Gravação curta demais', recordLonger: 'Grave um som de tosse mais longo',
    tooBrief: 'Gravação curta demais para analisar', minimumLength: 'É necessário pelo menos 0,5 segundo para a análise',
    noCough: 'Nenhuma tosse detectada', recordClear: 'Grave um som de tosse nítido para análise',
    noPattern: 'Nenhum padrão de tosse detectado', noCoughInRecording: 'Nenhuma tosse detectada nesta gravação',
    seconds: (n) => `${n} segundos`, durationLabel: (n) => `Duração: ${n} segundos`,
    causes: {
      postViral: ['Tosse pós-viral', 'Comum após infecções respiratórias'],
      allergies: ['Alergias', 'Pode haver gatilhos ambientais'],
      gerd: ['Refluxo gastroesofágico (DRGE)', 'O refluxo ácido pode causar tosse seca crônica'],
      cold: ['Resfriado comum', 'A causa mais frequente de tosse aguda'],
      bronchitis: ['Bronquite', 'Inflamação dos brônquios'],
      sinusitis: ['Sinusite', 'Gotejamento pós-nasal que causa tosse'],
      various: ['Causas diversas', 'Não foi possível determinar uma causa específica a partir da gravação'],
      environment: ['Fatores ambientais', 'Considere a qualidade do ar e os alérgenos'],
    },
    unableCharacteristics: 'Não foi possível determinar características específicas',
    management: [
      'A qualidade da gravação pode afetar a precisão da análise',
      'Em geral, ambientes silenciosos são preferíveis para um áudio nítido',
      'Costuma-se recomendar consultar um profissional de saúde se os sintomas persistirem',
    ],
    unablePattern: 'Não foi possível analisar o padrão com clareza', singleRecording: 'Gravação única',
    incomplete: 'A análise ficou incompleta', tryAgain: 'Grave novamente para obter melhores resultados',
  },
  vi: {
    tooShort: 'Bản ghi quá ngắn', recordLonger: 'Vui lòng ghi âm tiếng ho dài hơn',
    tooBrief: 'Bản ghi quá ngắn để phân tích', minimumLength: 'Cần tối thiểu 0,5 giây để phân tích',
    noCough: 'Không phát hiện tiếng ho', recordClear: 'Vui lòng ghi âm tiếng ho rõ ràng để phân tích',
    noPattern: 'Không phát hiện kiểu tiếng ho', noCoughInRecording: 'Không phát hiện tiếng ho trong bản ghi này',
    seconds: (n) => `${n} giây`, durationLabel: (n) => `Thời lượng: ${n} giây`,
    causes: {
      postViral: ['Ho sau nhiễm virus', 'Thường gặp sau nhiễm trùng đường hô hấp'],
      allergies: ['Dị ứng', 'Có thể có các tác nhân từ môi trường'],
      gerd: ['Trào ngược dạ dày thực quản (GERD)', 'Trào ngược axit có thể gây ho khan kéo dài'],
      cold: ['Cảm lạnh thông thường', 'Nguyên nhân thường gặp nhất của ho cấp tính'],
      bronchitis: ['Viêm phế quản', 'Tình trạng viêm ở các ống phế quản'],
      sinusitis: ['Viêm xoang', 'Dịch mũi chảy xuống họng gây ho'],
      various: ['Nhiều nguyên nhân khác nhau', 'Không thể xác định nguyên nhân cụ thể từ bản ghi'],
      environment: ['Yếu tố môi trường', 'Hãy lưu ý chất lượng không khí và các chất gây dị ứng'],
    },
    unableCharacteristics: 'Không thể xác định đặc điểm cụ thể',
    management: [
      'Chất lượng bản ghi có thể ảnh hưởng đến độ chính xác của phân tích',
      'Nơi yên tĩnh thường cho âm thanh rõ hơn',
      'Thông thường nên hỏi ý kiến chuyên gia y tế nếu triệu chứng kéo dài',
    ],
    unablePattern: 'Không thể phân tích rõ kiểu tiếng ho', singleRecording: 'Một bản ghi',
    incomplete: 'Phân tích chưa hoàn tất', tryAgain: 'Hãy ghi âm lại để có kết quả tốt hơn',
  },
  ru: {
    tooShort: 'Запись слишком короткая', recordLonger: 'Запишите более длинный звук кашля',
    tooBrief: 'Запись слишком короткая для анализа', minimumLength: 'Для анализа нужно не менее 0,5 секунды',
    noCough: 'Кашель не обнаружен', recordClear: 'Запишите чёткий звук кашля для анализа',
    noPattern: 'Характерный звук кашля не обнаружен', noCoughInRecording: 'В этой записи кашель не обнаружен',
    seconds: (n) => `${n} с`, durationLabel: (n) => `Длительность: ${n} с`,
    causes: {
      postViral: ['Поствирусный кашель', 'Часто бывает после респираторных инфекций'],
      allergies: ['Аллергия', 'Возможны раздражители в окружающей среде'],
      gerd: ['Гастроэзофагеальный рефлюкс (ГЭРБ)', 'Кислотный рефлюкс может вызывать хронический сухой кашель'],
      cold: ['Простуда', 'Самая частая причина острого кашля'],
      bronchitis: ['Бронхит', 'Воспаление бронхов'],
      sinusitis: ['Синусит', 'Кашель из-за стекания слизи по задней стенке глотки'],
      various: ['Различные причины', 'По записи не удалось определить конкретную причину'],
      environment: ['Факторы окружающей среды', 'Обратите внимание на качество воздуха и аллергены'],
    },
    unableCharacteristics: 'Не удалось определить конкретные характеристики',
    management: [
      'Качество записи может влиять на точность анализа',
      'Для чёткой записи обычно лучше подходит тихое помещение',
      'При сохраняющихся симптомах обычно рекомендуют обратиться к врачу',
    ],
    unablePattern: 'Не удалось чётко проанализировать характер кашля', singleRecording: 'Одна запись',
    incomplete: 'Анализ не завершён', tryAgain: 'Попробуйте записать ещё раз, чтобы получить более точный результат',
  },
  hi: {
    tooShort: 'रिकॉर्डिंग बहुत छोटी है', recordLonger: 'कृपया खांसी की आवाज़ थोड़ी देर और रिकॉर्ड करें',
    tooBrief: 'रिकॉर्डिंग इतनी छोटी है कि इसका विश्लेषण नहीं हो सकता', minimumLength: 'विश्लेषण के लिए कम से कम 0.5 सेकंड चाहिए',
    noCough: 'खांसी नहीं मिली', recordClear: 'विश्लेषण के लिए कृपया खांसी की साफ़ आवाज़ रिकॉर्ड करें',
    noPattern: 'खांसी जैसी कोई आवाज़ नहीं मिली', noCoughInRecording: 'इस रिकॉर्डिंग में खांसी नहीं मिली',
    seconds: (n) => `${n} सेकंड`, durationLabel: (n) => `अवधि: ${n} सेकंड`,
    causes: {
      postViral: ['वायरल संक्रमण के बाद की खांसी', 'सांस के संक्रमण के बाद अक्सर होती है'],
      allergies: ['एलर्जी', 'आसपास के माहौल में एलर्जी पैदा करने वाली चीज़ें हो सकती हैं'],
      gerd: ['एसिड रिफ्लक्स (GERD)', 'एसिड रिफ्लक्स से लंबे समय तक सूखी खांसी हो सकती है'],
      cold: ['सामान्य सर्दी-ज़ुकाम', 'अचानक शुरू हुई खांसी का सबसे आम कारण'],
      bronchitis: ['ब्रोंकाइटिस', 'सांस की नलियों में सूजन'],
      sinusitis: ['साइनसाइटिस', 'नाक का बलगम गले में गिरने से होने वाली खांसी'],
      various: ['कई तरह के कारण', 'रिकॉर्डिंग से कोई खास कारण तय नहीं हो सका'],
      environment: ['आसपास के माहौल से जुड़े कारण', 'हवा की गुणवत्ता और एलर्जी पैदा करने वाली चीज़ों पर ध्यान दें'],
    },
    unableCharacteristics: 'खास लक्षण तय नहीं हो सके',
    management: [
      'रिकॉर्डिंग की गुणवत्ता से विश्लेषण की सटीकता पर असर पड़ सकता है',
      'साफ़ रिकॉर्डिंग के लिए आम तौर पर शांत जगह बेहतर रहती है',
      'लक्षण बने रहें तो आम तौर पर डॉक्टर से मिलने की सलाह दी जाती है',
    ],
    unablePattern: 'खांसी के पैटर्न का साफ़ विश्लेषण नहीं हो सका', singleRecording: 'एक रिकॉर्डिंग',
    incomplete: 'विश्लेषण पूरा नहीं हुआ', tryAgain: 'ज़्यादा सटीक नतीजे के लिए कृपया दोबारा रिकॉर्ड करें',
  },
};

// Added to the prompt only for a non-English request. Enum values stay English because the apps
// compare them and translate them on the phone.
function languageInstruction(language: Language | undefined): string {
  if (!language) return '';
  return `

LANGUAGE: Write every free-text value in ${LANGUAGES[language]}: "message", "characteristics", "condition", "description", "managementApproaches", "soundPattern", "frequency", "duration" and "additionalNotes". Use plain everyday words a patient understands, and keep the same cautious, non-diagnostic tone. Keep all JSON keys in English, and keep these values in English exactly as listed: "coughType" (dry, wet, productive, barking, whooping, unknown), "severity" (mild, moderate, severe), "likelihood" (low, medium, high) and "urgency" (routine, soon, urgent).`;
}

// Define types
interface CoughAnalysisRequest {
  userId: string;
  audioData: string; // Base64 encoded audio
  audioFormat: string; // e.g., 'm4a', 'wav'
  duration: number; // Duration in seconds
  language?: string; // Optional: "es", "pt", "vi", "ru" or "hi". Absent or anything else means English.
  metadata?: {
    symptoms?: string[];
    recentIllness?: boolean;
    smoker?: boolean;
    age?: number;
  };
}

interface CoughAnalysisResponse {
  analysisId: string;
  timestamp: number;
  results: {
    coughType: 'dry' | 'wet' | 'productive' | 'barking' | 'whooping' | 'unknown';
    severity: 'mild' | 'moderate' | 'severe';
    characteristics: string[];
    potentialCauses: Array<{
      condition: string;
      likelihood: 'low' | 'medium' | 'high';
      description: string;
    }>;
    managementApproaches: string[];
    urgency: 'routine' | 'soon' | 'urgent';
    confidence: number; // 0-1
  };
  insights: {
    soundPattern: string;
    frequency: string;
    duration: string;
    additionalNotes: string[];
  };
}

export const analyzeCough = onCall<CoughAnalysisRequest>(
  {
    region: 'us-central1',
    cors: true,
    maxInstances: 100,
    memory: '1GiB',
    timeoutSeconds: 540,
  },
  async (request) => {
    try {
      // Validate authentication
      if (!request.auth) {
        throw new HttpsError('unauthenticated', 'User must be authenticated');
      }

      const { userId, audioData, audioFormat, duration, metadata } = request.data;

      // Validate request data
      if (!userId || !audioData || !audioFormat || !duration) {
        throw new HttpsError('invalid-argument', 'Missing required fields');
      }

      // Validate user matches auth
      if (userId !== request.auth.uid) {
        throw new HttpsError('permission-denied', 'User ID mismatch');
      }

      logger.info(`Starting cough analysis for user: ${userId}`);

      // Convert audio data to buffer for analysis
      const timestamp = Date.now();
      const audioBuffer = Buffer.from(audioData, 'base64');
      
      // Optional: Save audio to Cloud Storage (commented out for privacy)
      // If you want to enable audio storage, uncomment the following:
      /*
      try {
        const audioFileName = `cough-recordings/${userId}/${timestamp}.${audioFormat}`;
        const bucket = storage.bucket(); // Uses default bucket
        const file = bucket.file(audioFileName);
        
        await file.save(audioBuffer, {
          metadata: {
            contentType: `audio/${audioFormat}`,
            metadata: {
              userId,
              timestamp: timestamp.toString(),
              duration: duration.toString(),
            },
          },
        });
        logger.info(`Audio saved to Cloud Storage: ${audioFileName}`);
      } catch (storageError) {
        logger.error('Failed to save audio to Cloud Storage:', storageError);
        // Continue with analysis even if storage fails
      }
      */

      // Analyze cough using Vertex AI
      const language = normalizeLanguage(request.data.language);
      const analysis = await analyzeCoughWithAI(audioBuffer, audioFormat, duration, metadata, language);

      // Create analysis document
      const analysisId = db.collection('analyses').doc().id;
      const analysisDoc: CoughAnalysisResponse = {
        analysisId,
        timestamp,
        results: analysis.results,
        insights: analysis.insights,
      };

      // Save to Firestore (without audio path since we're not storing audio)
      await db.collection('users').doc(userId).collection('analyses').doc(analysisId).set({
        ...analysisDoc,
        metadata,
      });

      // Update user's last analysis timestamp
      await db.collection('users').doc(userId).set({
        lastAnalysisAt: timestamp,
        totalAnalyses: FieldValue.increment(1),
      }, { merge: true });

      logger.info(`Cough analysis completed for user: ${userId}, analysis: ${analysisId}`);

      return analysisDoc;
    } catch (error) {
      logger.error('Error in cough analysis:', error);
      
      if (error instanceof HttpsError) {
        throw error;
      }
      
      throw new HttpsError('internal', 'An error occurred during analysis');
    }
  }
);

// Analyze cough using Vertex AI
async function analyzeCoughWithAI(
  audioBuffer: Buffer,
  audioFormat: string,
  duration: number,
  _metadata?: any,
  language?: Language
): Promise<{ results: any; insights: any }> {
  const S = STRINGS[language ?? 'en'];
  try {
    logger.info(`Starting AI analysis with Vertex AI (${USE_GEMINI_3 ? GEMINI_3_MODEL : GEMINI_2_MODEL})`);
    
    // Pre-check: Very short recordings are likely noise/silence
    if (duration < 0.5) {
      logger.info('Recording too short, likely no cough');
      return {
        results: {
          coughType: 'none',
          severity: 'none',
          characteristics: [S.tooShort],
          potentialCauses: [],
          managementApproaches: [S.recordLonger],
          urgency: 'none',
          confidence: 1.0
        },
        insights: {
          soundPattern: S.tooBrief,
          frequency: 'N/A',
          duration: S.seconds(duration.toFixed(1)),
          additionalNotes: [S.minimumLength]
        }
      };
    }

    // Convert audio buffer to base64 for Gemini
    const audioBase64 = audioBuffer.toString('base64');

    // Clear prompt with better cough detection
    const prompt = `CRITICAL: You must determine if this audio contains an ACTUAL COUGH.

A COUGH is:
- An explosive expulsion of air from lungs
- Has a distinct "cough" sound pattern
- NOT talking, singing, humming, or other vocalizations
- NOT breathing, sighing, or clearing throat gently

If you hear:
- SILENCE: return {"noCoughDetected":true,"message":"No sound detected"}
- SPEECH/TALKING: return {"noCoughDetected":true,"message":"Speech detected, not a cough"}
- OTHER SOUNDS: return {"noCoughDetected":true,"message":"Non-cough sound detected"}

ONLY if you hear an ACTUAL MEDICAL COUGH, analyze it:

Severity (be conservative - err on the side of lower severity):
- MILD (60% of coughs): Light cough, voluntary cough, single coughs, throat clearing
- MODERATE (35% of coughs): Typical sick person cough, multiple coughs, productive cough, mild wheeze
- SEVERE (5% of coughs): RARE - only for extreme distress, uncontrollable coughing fits, gasping for air, stridor

Type (based on sound quality):
- DRY: No mucus, scratchy sound
- WET: Mucus/fluid sounds
- PRODUCTIVE: Clearing mucus
- BARKING: Seal-like sound

If cough detected, return (default to routine urgency unless severe):
{"results":{"coughType":"[actual type]","severity":"[actual severity]","characteristics":["[trait 1]","[trait 2]"],"potentialCauses":[{"condition":"[condition]","likelihood":"high|medium|low","description":"[description]"}],"managementApproaches":["[approach 1]","[approach 2]"],"urgency":"routine|soon|urgent","confidence":0.5},"insights":{"soundPattern":"[what you hear]","frequency":"single","duration":"${duration.toFixed(1)}s","additionalNotes":["[note]"]}}

Urgency guide:
- routine: Most coughs (can wait for regular appointment)
- soon: Persistent cough with concerning features
- urgent: ONLY if severe distress, difficulty breathing, or choking${languageInstruction(language)}`;

    // Build request contents for new SDK
    const contents = [
      {
        role: 'user' as const,
        parts: [
          { text: systemInstruction + '\n\n' + prompt },
          {
            inlineData: {
              mimeType: `audio/${audioFormat === 'm4a' ? 'mp4' : audioFormat}`,
              data: audioBase64,
            },
          },
        ],
      },
    ];

    // Generation config
    const config: any = {
      temperature: 0.3,
      maxOutputTokens: 4000,
      topP: 0.95,
      responseMimeType: 'application/json',
    };

    // Add thinking config for Gemini 3 (improves medical analysis accuracy)
    // Using 'low' for balance between speed and accuracy (options: minimal, low, medium, high)
    if (USE_GEMINI_3) {
      config.thinkingConfig = {
        thinkingLevel: 'LOW',
      };
    }

    // Select the appropriate client and model
    const primaryClient = USE_GEMINI_3 ? genAI_Global : genAI_Regional;
    const primaryModel = USE_GEMINI_3 ? GEMINI_3_MODEL : GEMINI_2_MODEL;

    // Send audio to Gemini with native audio support
    let response;
    try {
      response = await primaryClient.models.generateContent({
        model: primaryModel,
        contents,
        config,
      });
    } catch (modelError) {
      if (!USE_GEMINI_3) {
        throw modelError;
      }
      try {
        // Fallback to Gemini 3.1 Pro if Gemini 3.8 Flash fails
        logger.warn(`${GEMINI_3_MODEL} failed, falling back to ${GEMINI_3_FALLBACK_MODEL}:`, modelError);
        response = await genAI_Global.models.generateContent({
          model: GEMINI_3_FALLBACK_MODEL,
          contents,
          config,
        });
      } catch (fallbackError) {
        // Fallback to Gemini 2.5 if Gemini 3 models fail
        logger.warn(`${GEMINI_3_FALLBACK_MODEL} failed, falling back to ${GEMINI_2_MODEL}:`, fallbackError);
        const fallbackConfig = { ...config };
        delete fallbackConfig.thinkingConfig; // Remove Gemini 3 specific config
        response = await genAI_Regional.models.generateContent({
          model: GEMINI_2_MODEL,
          contents,
          config: fallbackConfig,
        });
      }
    }
    const text = response.text || '';
    
    logger.info('AI response received');
    logger.info('AI response text:', text);

    // Parse the JSON response
    try {
      const jsonMatch = text.match(/\{[\s\S]*\}/);
      if (jsonMatch) {
        const analysisData = JSON.parse(jsonMatch[0]);
        
        // Check if no cough was detected
        if (analysisData.noCoughDetected) {
          logger.info('No cough detected in recording');
          return {
            results: {
              coughType: 'none',
              severity: 'none',
              characteristics: [S.noCough],
              potentialCauses: [],
              managementApproaches: [S.recordClear],
              urgency: 'none',
              confidence: 1.0
            },
            insights: {
              soundPattern: S.noPattern,
              frequency: 'N/A',
              duration: S.seconds(duration.toFixed(1)),
              additionalNotes: [analysisData.message || S.noCoughInRecording]
            }
          };
        }
        
        return analysisData;
      }
    } catch (parseError) {
      logger.error('Failed to parse AI response:', parseError);
    }

    // Fallback to structured response if parsing fails
    return generateStructuredAnalysis(duration, text, language);
  } catch (error) {
    logger.error('Vertex AI analysis failed:', error);
    throw new HttpsError('internal', 'AI analysis failed. Please try again.');
  }
}

// Generate structured analysis from AI text response
function generateStructuredAnalysis(duration: number, aiResponse: string, language?: Language): { results: any; insights: any } {
  const S = STRINGS[language ?? 'en'];
  const cause = (key: keyof ServerStrings['causes'], likelihood: string) => ({ condition: S.causes[key][0], likelihood, description: S.causes[key][1] });
  // Extract key information from AI response using simple pattern matching
  const coughType = aiResponse.match(/(?:dry|wet|productive|barking|whooping)/i)?.[0]?.toLowerCase() || 'unknown';
  const severity = aiResponse.match(/(?:mild|moderate|severe)/i)?.[0]?.toLowerCase() || 'unknown';
  
  // Return basic potential causes based on cough type
  const potentialCauses = coughType === 'dry' ? [
    cause('postViral', 'medium'),
    cause('allergies', 'medium'),
    cause('gerd', 'low')
  ] : coughType === 'wet' || coughType === 'productive' ? [
    cause('cold', 'high'),
    cause('bronchitis', 'medium'),
    cause('sinusitis', 'low')
  ] : [
    cause('various', 'medium'),
    cause('environment', 'medium')
  ];

  return {
    results: {
      coughType: coughType as any,
      severity: severity as any,
      characteristics: [
        S.unableCharacteristics,
        S.durationLabel(duration.toFixed(1))
      ],
      potentialCauses,
      managementApproaches: [...S.management],
      urgency: 'routine',
      confidence: 0.3
    },
    insights: {
      soundPattern: S.unablePattern,
      frequency: S.singleRecording,
      duration: S.seconds(duration.toFixed(1)),
      additionalNotes: [
        S.incomplete,
        S.tryAgain
      ]
    }
  };
}

// Get analysis history
export const getAnalysisHistory = onCall(
  {
    region: 'us-central1',
    cors: true,
  },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError('unauthenticated', 'User must be authenticated');
    }

    const userId = request.auth.uid;
    const limit = request.data.limit || 10;

    try {
      const analyses = await db
        .collection('users')
        .doc(userId)
        .collection('analyses')
        .orderBy('timestamp', 'desc')
        .limit(limit)
        .get();

      const history = analyses.docs.map(doc => ({
        id: doc.id,
        ...doc.data(),
      }));

      return { history };
    } catch (error) {
      logger.error('Error fetching analysis history:', error);
      throw new HttpsError('internal', 'Failed to fetch history');
    }
  }
);

