\
#define DISCORDPP_IMPLEMENTATION
#include "discordpp.h"
#include <jni.h>
#include <android/log.h>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <thread>
#include <utility>

#define TAG "ActifyDiscord"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {
std::mutex gMutex;
std::condition_variable gCv;
std::thread gWorker;
std::atomic<bool> gRunning{false};
bool gStarted = false;
uint64_t gApplicationId = 0;
struct Command { int kind = 0; std::string app; std::string category; uint64_t started = 0; };
Command gPending;
std::string gStatus = "Disconnected";
std::shared_ptr<discordpp::Client> gClient;

void setStatus(const std::string& s) { std::lock_guard<std::mutex> lock(gMutex); gStatus = s; }
void workerMain(uint64_t appId) {
    try {
        gClient = std::make_shared<discordpp::Client>();
        gClient->SetApplicationId(appId);
        setStatus("Connected to Discord RPC transport");
        LOGI("Discord SDK initialized for app id %llu", (unsigned long long)appId);
        while (gRunning.load()) {
            Command cmd;
            {
                std::unique_lock<std::mutex> lock(gMutex);
                gCv.wait_for(lock, std::chrono::milliseconds(16), [] { return gPending.kind != 0 || !gRunning.load(); });
                cmd = std::move(gPending);
                gPending = Command{};
            }
            if (!gRunning.load()) break;
            if (cmd.kind == 1 && gClient) {
                discordpp::Activity activity;
                activity.SetType(discordpp::ActivityTypes::Playing);
                activity.SetName(cmd.app.empty() ? "Unknown app" : cmd.app);
                activity.SetDetails(cmd.category.empty() ? "Using an app" : cmd.category);
                activity.SetState("Tracked by Actify");
                if (cmd.started > 0) {
                    discordpp::ActivityTimestamps ts;
                    ts.SetStart(cmd.started / 1000ULL);
                    activity.SetTimestamps(ts);
                }
                gClient->UpdateRichPresence(std::move(activity), [](discordpp::ClientResult result) {
                    if (result.Successful()) setStatus("Presence published");
                    else { setStatus("Discord rejected presence update"); LOGE("Presence update failed"); }
                });
            } else if (cmd.kind == 2 && gClient) {
                gClient->ClearRichPresence();
                setStatus("Presence cleared");
            }
            discordpp::RunCallbacks();
        }
    } catch (...) {
        setStatus("Discord SDK initialization failed");
        LOGE("Discord SDK worker threw an exception");
    }
    gClient.reset();
    setStatus("Disconnected");
}
std::string fromJString(JNIEnv* env, jstring value) {
    if (!value) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string out = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(value, chars);
    return out;
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_actify_app_DiscordRpc_nativeStart(JNIEnv*, jobject, jlong appId) {
    if (appId <= 0) { setStatus("Missing Discord Application ID"); return JNI_FALSE; }
    std::lock_guard<std::mutex> lock(gMutex);
    if (gStarted) return JNI_TRUE;
    gApplicationId = static_cast<uint64_t>(appId);
    gRunning.store(true);
    gStarted = true;
    gWorker = std::thread(workerMain, gApplicationId);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_actify_app_DiscordRpc_nativeUpdate(JNIEnv* env, jobject, jstring app, jstring category, jlong started) {
    std::lock_guard<std::mutex> lock(gMutex);
    if (!gStarted || !gRunning.load()) return JNI_FALSE;
    gPending.kind = 1;
    gPending.app = fromJString(env, app);
    gPending.category = fromJString(env, category);
    gPending.started = started > 0 ? static_cast<uint64_t>(started) : 0;
    gCv.notify_one();
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_actify_app_DiscordRpc_nativeClear(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(gMutex);
    if (!gStarted || !gRunning.load()) return;
    gPending = Command{};
    gPending.kind = 2;
    gCv.notify_one();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_actify_app_DiscordRpc_nativeStatus(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> lock(gMutex);
    return env->NewStringUTF(gStatus.c_str());
}

extern "C" JNIEXPORT void JNICALL JNI_OnUnload(JavaVM*, void*) {
    gRunning.store(false); gCv.notify_all();
    if (gWorker.joinable()) gWorker.join();
    gStarted = false;
}
