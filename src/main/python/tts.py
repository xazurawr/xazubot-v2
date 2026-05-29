import os
import uuid
import configparser
import tempfile
from flask import Flask, request, send_file, jsonify
from silero_tts.silero_tts import SileroTTS
from rvc_python.infer import RVCInference

app = Flask(__name__)

sileroTTSMale = SileroTTS(model_id="v5_ru", language="ru", speaker="eugene",
                          sample_rate=48000, device="cuda")
sileroTTSFemale = SileroTTS(model_id='v5_ru', language='ru', speaker="xenia",
                            sample_rate=48000, device='cuda')

def sileroSynthesis(SILERO_SPEAKER, text, SILERO_PATH):
    if SILERO_SPEAKER == "male":
        sileroTTSMale.tts(text, SILERO_PATH)

    elif SILERO_SPEAKER == "female":
        sileroTTSFemale.tts(text, SILERO_PATH)

@app.route('/synthesize', methods=['POST'])
def synthesize():
    data = request.get_json()
    text = data["text"]
    model = data["model"]

    config = configparser.ConfigParser()
    config.read(rf"resources\rvc\{model}\config.ini")

    RVC_MODEL_PATH = rf"resources\rvc\{model}\{model}.pth"
    RVC_INDEX_PATH = rf"resources\rvc\{model}\{model}.index"

    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        SILERO_PATH = tmp.name
    sileroSynthesis(config.get("settings", "SILERO_SPEAKER"), text, SILERO_PATH)

    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        RVC_PATH = tmp.name

    rvc = RVCInference(device=config.get("settings", "RVC_DEVICE"))
    rvc.load_model(RVC_MODEL_PATH)
    rvc.index_path = RVC_INDEX_PATH
    rvc.f0method = config.get("settings", "RVC_F0_METHOD")
    rvc.f0up_key = config.getfloat("settings", "RVC_F0UP_KEY")
    rvc.index_rate = config.getfloat("settings", "RVC_INDEX_RATE")
    rvc.filter_radius = config.getint("settings", "RVC_FILTER_RADIUS")
    rvc.rms_mix_rate = config.getfloat("settings", "RVC_RMS_MIX_RATE")
    rvc.protect = config.getfloat("settings", "RVC_PROTECT")
    rvc.infer_file(SILERO_PATH, RVC_PATH)

    response = send_file(RVC_PATH, mimetype='audio/wav', as_attachment=False)
    @response.call_on_close
    def cleanup():
        try:
            os.unlink(SILERO_PATH)
            os.unlink(RVC_PATH)
        except:
            pass
    return response

if __name__ == '__main__':
    app.run(host='127.0.0.1', port=5000, debug=False)