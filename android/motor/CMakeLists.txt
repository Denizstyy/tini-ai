# Tini'nin telefonda çalışan iki programı, tek bir ggml ile:
#   llama-server  düşünür ve resme bakar (llama.cpp)
#   tini-ciz      resim çizer (stable-diffusion.cpp ve cizer.cpp)
cmake_minimum_required(VERSION 3.22)
project(tini_motor C CXX)

function(ayar ad deger)
    set(${ad} ${deger} CACHE STRING "" FORCE)
endfunction()

set(LLAMA "${CMAKE_CURRENT_SOURCE_DIR}/../llama.cpp")
set(CIZIM "${CMAKE_CURRENT_SOURCE_DIR}/../stable-diffusion.cpp")
add_compile_definitions(GGML_MAX_NAME=160) # stable-diffusion.cpp uzun adlar kullanır; ikisi de aynı değeri görmeli.
add_compile_options(-g0) # Hata ayıklama bilgisi APK'ya girmiyor, derlemeyi yavaşlatıyor.

ayar(BUILD_SHARED_LIBS ON)
ayar(GGML_NATIVE OFF)
ayar(GGML_BACKEND_DL ON)
ayar(GGML_CPU_ALL_VARIANTS ON) # Her işlemci kuşağı için ayrı kitaplık; uygunu açılışta seçilir.
foreach(kapali GGML_OPENMP GGML_LLAMAFILE GGML_CCACHE LLAMA_OPENSSL LLAMA_BUILD_TESTS LLAMA_BUILD_EXAMPLES
        LLAMA_BUILD_UI LLAMA_USE_PREBUILT_UI LLAMA_BUILD_APP LLAMA_SUBPROCESS)
    ayar(${kapali} OFF)
endforeach()
ayar(LLAMA_BUILD_COMMON ON)
ayar(LLAMA_BUILD_TOOLS ON)
ayar(LLAMA_BUILD_SERVER ON)
add_subdirectory("${LLAMA}" llama)

ayar(SD_USE_UPSTREAM_GGML ON)
ayar(SD_BUILD_SHARED_GGML_LIB ON)
ayar(SD_GGML_SOURCE_DIR "${LLAMA}/ggml")
foreach(kapali SD_BUILD_EXAMPLES SD_WEBP SD_WEBM SD_OPENSSL SD_BUILD_PCH)
    ayar(${kapali} OFF)
endforeach()
add_subdirectory("${CIZIM}" cizim EXCLUDE_FROM_ALL)
# Gerekmeyen parçaların yerine yerine.cpp geçer.
get_target_property(kaynak stable-diffusion SOURCES)
list(FILTER kaynak EXCLUDE REGEX "(tokenizers/vocab/vocab|dgl/ops/ffmpeg_process)\\.cpp$")
set_target_properties(stable-diffusion PROPERTIES SOURCES "${kaynak}")
target_compile_options(stable-diffusion PRIVATE -Os) # Ağır hesabı ggml yapar; burada küçük olması önemli.

add_executable(tini-ciz cizer.cpp yerine.cpp)
target_include_directories(tini-ciz PRIVATE "${CIZIM}/src")
target_link_libraries(tini-ciz PRIVATE stable-diffusion)
set_target_properties(tini-ciz PROPERTIES RUNTIME_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/bin") # İşlemci kitaplıklarının yanı
