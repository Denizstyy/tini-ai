// tini-ciz MODEL ÇIKTI.png TOHUM İŞ_PARÇACIĞI
// Tarifi standart girdiden okur, 512x512 bir resim çizer ve kapanır. Hangi aşamada olduğunu standart çıktıya
// satır satır, olanı biteni ve hatayı ("HATA ...") standart hataya yazar. Ağa bağlanmaz.
#include <cstdio>
#include <cstdlib>
#include <iostream>
#include <iterator>
#include <string>

#include "stable-diffusion.h"
#define STB_IMAGE_WRITE_IMPLEMENTATION
#define STB_IMAGE_WRITE_STATIC
#include "stb_image_write.h"

static int hata(const char* nerede) {
    std::fprintf(stderr, "HATA %s: %s\n", nerede, sd_get_last_error());
    return 1;
}

int main(int argc, char** argv) {
    if (argc != 5) {
        std::fprintf(stderr, "Kullanım: tini-ciz MODEL ÇIKTI.png TOHUM İŞ_PARÇACIĞI < tarif\n");
        return 2;
    }
    const std::string tarif{std::istreambuf_iterator<char>(std::cin), {}};
    sd_set_log_callback([](sd_log_level_t onem, const char* yazi, void*) {
        if (onem >= SD_LOG_INFO) std::fprintf(stderr, "%s", yazi);
    }, nullptr, false);

    sd_ctx_opt_t* model = sd_ctx_opt_create();
    sd_ctx_t* cizer = nullptr;
    if (sd_opt_set_string(model, "model_path", argv[1]) || sd_opt_set_int(model, "n_threads", std::atoi(argv[4])) ||
        sd_opt_set_bool(model, "enable_mmap", true) ||           // Ağırlıklar dosyadan okunur, belleği doldurmaz.
        sd_opt_set_bool(model, "run_once", true) ||              // İşi biten parça hemen bırakılır.
        sd_opt_set_string(model, "conv_direct_mode", "on") ||    // Aynı resim, daha az bellek.
        sd_ctx_create(model, &cizer)) {
        return hata("model");
    }
    sd_progress_options_t siklik{};
    sd_ctx_set_progress_callback(cizer, [](const sd_generation_progress_t* p, void*) {
        std::printf("%s %lld %lld\n", p->stage, (long long) p->completed, (long long) p->total);
        std::fflush(stdout);
    }, nullptr, &siklik);

    sd_img_gen_opt_t* is = sd_img_gen_opt_create();
    sd_result_t* sonuc = nullptr;
    if (sd_opt_set_string(is, "prompt", tarif.c_str()) || sd_opt_set_int(is, "width", 512) || sd_opt_set_int(is, "height", 512) ||
        sd_opt_set_int(is, "seed", std::atoll(argv[3])) || sd_opt_set_int(is, "sample.steps", 1) ||  // Model tek adımda çizer.
        sd_opt_set_float(is, "sample.guidance.txt_cfg", 1.0) || sd_generate_image(cizer, is, &sonuc)) {
        return hata("çizim");
    }
    const sd_tensor_t* resim = sd_result_get_image(sonuc, 0);
    if (resim == nullptr) return hata("resim");
    const int kanal = (int) sd_tensor_dim(resim, 0), en = (int) sd_tensor_dim(resim, 1), boy = (int) sd_tensor_dim(resim, 2);
    if (!stbi_write_png(argv[2], en, boy, kanal, sd_tensor_data(resim), en * kanal)) {
        std::fprintf(stderr, "HATA kayıt: %s yazılamadı\n", argv[2]);
        return 1;
    }
    return 0;
}
