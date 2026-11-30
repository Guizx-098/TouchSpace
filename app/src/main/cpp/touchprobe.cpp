#include "TouchTransformerTest.h"
#include "TouchTransformer.h"
#include <jni.h>
#include <linux/input.h>
#include <linux/uinput.h>
#include <sys/ioctl.h>
#include <fcntl.h>
#include <unistd.h>
#include <cerrno>
#include <cstring>
#include <sstream>
#include <string>

static std::string errorText(const char* operation) {
    std::ostringstream out;
    out << operation << " falhou: errno=" << errno
        << " (" << std::strerror(errno) << ")";
    return out.str();
}

static bool setAbs(int fd, int code, int minimum, int maximum) {
    uinput_abs_setup setup{};
    setup.code = static_cast<__u16>(code);
    setup.absinfo.minimum = minimum;
    setup.absinfo.maximum = maximum;
    return ioctl(fd, UI_ABS_SETUP, &setup) == 0;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_guizx_touchspace_ProbeUserService_nativeProbe(
        JNIEnv* env, jclass, jstring eventPath, jfloat scaleX, jfloat scaleY) {

    if (!runTouchTransformerSelfTest()) {
        return env->NewStringUTF("ERRO: teste interno do motor X/Y falhou.");
    }

    TouchTransformer transformer;
    transformer.setScale(scaleX, scaleY);

    const char* path = env->GetStringUTFChars(eventPath, nullptr);
    if (!path) {
        return env->NewStringUTF("ERRO: caminho inválido");
    }

    int touchFd = open(path, O_RDONLY | O_CLOEXEC | O_NONBLOCK);
    env->ReleaseStringUTFChars(eventPath, path);

    if (touchFd < 0) {
        std::string msg = errorText("Abrir touchscreen");
        return env->NewStringUTF(msg.c_str());
    }
    // Teste breve de captura exclusiva; libera imediatamente.
    if (ioctl(touchFd, EVIOCGRAB, 1) < 0) {
        std::string msg = errorText("EVIOCGRAB: captura não permitida");
        close(touchFd);
        return env->NewStringUTF(msg.c_str());
    }

    if (ioctl(touchFd, EVIOCGRAB, 0) < 0) {
        std::string msg = errorText("EVIOCGRAB: falha ao liberar");
        close(touchFd);
        return env->NewStringUTF(msg.c_str());
    }

    close(touchFd);

    int uiFd = open(
        "/dev/uinput",
        O_WRONLY | O_NONBLOCK | O_CLOEXEC
    );

    if (uiFd < 0) {
        std::string msg = errorText("Abrir /dev/uinput");
        return env->NewStringUTF(msg.c_str());
    }

    bool ok =
        ioctl(uiFd, UI_SET_EVBIT, EV_KEY) == 0 &&
        ioctl(uiFd, UI_SET_EVBIT, EV_ABS) == 0 &&
        ioctl(uiFd, UI_SET_KEYBIT, BTN_TOUCH) == 0 &&
        ioctl(uiFd, UI_SET_ABSBIT, ABS_MT_SLOT) == 0 &&
        ioctl(uiFd, UI_SET_ABSBIT, ABS_MT_TRACKING_ID) == 0 &&
        ioctl(uiFd, UI_SET_ABSBIT, ABS_MT_POSITION_X) == 0 &&
        ioctl(uiFd, UI_SET_ABSBIT, ABS_MT_POSITION_Y) == 0 &&
        ioctl(uiFd, UI_SET_ABSBIT, ABS_MT_TOUCH_MAJOR) == 0 &&
        ioctl(uiFd, UI_SET_ABSBIT, ABS_MT_PRESSURE) == 0 &&
        ioctl(uiFd, UI_SET_PROPBIT, INPUT_PROP_DIRECT) == 0;

    if (ok) {
        ok =
            setAbs(uiFd, ABS_MT_SLOT, 0, 9) &&
            setAbs(uiFd, ABS_MT_TRACKING_ID, 0, 65535) &&
            setAbs(uiFd, ABS_MT_POSITION_X, 0, 10799) &&
            setAbs(uiFd, ABS_MT_POSITION_Y, 0, 23399) &&
            setAbs(uiFd, ABS_MT_TOUCH_MAJOR, 0, 255) &&
            setAbs(uiFd, ABS_MT_PRESSURE, 0, 1000);
    }

    if (!ok) {
        std::string msg = errorText("Configurar uinput");
        close(uiFd);
        return env->NewStringUTF(msg.c_str());
    }

    uinput_setup setup{};
    setup.id.bustype = BUS_VIRTUAL;
    setup.id.vendor = 0x1209;
    setup.id.product = 0x5453;
    setup.id.version = 1;
    std::strncpy(
        setup.name,
        "TouchSpace Probe",
        UINPUT_MAX_NAME_SIZE - 1
    );

    if (ioctl(uiFd, UI_DEV_SETUP, &setup) < 0) {
        std::string msg = errorText("UI_DEV_SETUP");
        close(uiFd);
        return env->NewStringUTF(msg.c_str());
    }

    if (ioctl(uiFd, UI_DEV_CREATE) < 0) {
        std::string msg = errorText("UI_DEV_CREATE");
        close(uiFd);
        return env->NewStringUTF(msg.c_str());
    }

    bool destroyed = ioctl(uiFd, UI_DEV_DESTROY) == 0;
    int savedErrno = errno;
    close(uiFd);

    if (!destroyed) {
        errno = savedErrno;
        std::string msg = errorText("UI_DEV_DESTROY");
        return env->NewStringUTF(msg.c_str());
    }

    const std::string message =
        "OK: event6 aberto; dispositivo virtual criado e destruído. "
        "Nenhum toque real foi interceptado. "
        "Configuração recebida: X=" + std::to_string(scaleX) +
        " Y=" + std::to_string(scaleY);

    return env->NewStringUTF(message.c_str());
}
