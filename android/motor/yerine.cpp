// stable-diffusion.cpp'nin Tini'ye gerekmeyen parçalarının yerine geçenler.
#include "dgl/ops/ffmpeg_process.h"
#include "tokenizers/vocab/clip_merges.hpp"
#include "tokenizers/vocab/vocab.h"

// Kelime listeleri: yalnızca kullanılan modelinki (CLIP) dolu. Ötekiler 30 MB tutuyor.
std::string load_clip_merges() { return {reinterpret_cast<const char*>(clip_merges_utf8_c_str), sizeof(clip_merges_utf8_c_str)}; }
std::string load_qwen2_merges() { return {}; }
std::string load_mistral_merges() { return {}; }
std::string load_mistral_vocab_json() { return {}; }
std::string load_t5_tokenizer_json() { return {}; }
std::string load_umt5_tokenizer_json() { return {}; }
std::string load_gemma_merges() { return {}; }
std::string load_gemma_vocab_json() { return {}; }

// Video: başka program çalıştırır, Android 8'de olmayan bir çağrı ister.
namespace sd::dgl::ops {
    bool ffmpeg_available(bool) { return false; }
    FFmpegOutput run_ffmpeg(const std::vector<std::filesystem::path>&, const std::vector<uint8_t>&, size_t) { return {}; }
}
