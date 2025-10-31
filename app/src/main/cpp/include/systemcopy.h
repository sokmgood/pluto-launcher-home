

#ifndef SYSTEM_COPY_THREAD
#define SYSTEM_COPY_THREAD

#include <binder/IInterface.h>
#include <cutils/compiler.h>
#include <fstream>
#include <thread>
#include <vector>

using namespace std;
using namespace android;


struct sMemCheckTarget {
    const char* program_name;
    const char* system_command;
    unsigned int max_size;
    unsigned int counter;
};


namespace hwcontrol {

class SystemCopyThread {
    public:
        static SystemCopyThread *startToRun(bool detach=true);
        
        SystemCopyThread();

        std::string m_origin;
        std::string m_destin;
        thread *m_thread;
        void run();
        bool startCopy(const String16& source, const String16& destin);

        bool m_rebootFlag;
        bool m_needToJoin;
        int m_progress;
        int getProgress();
        bool copyInternal();
        bool copy2Internal();
};


class WorkAfterDark {
    public: 

        static void hwcomposerCVBSEnable(bool enable);
        static void checkSdCardDirectory();
        static unsigned int getMemUsage(std::string processName);
        static void getCurrentTime(int *hour, int *min, int *sec);
        static std::vector<std::string> split(std::string targetStr, std::string token);
        static bool checkDuplicatedProcess(std::string processName);
        static void clearCachedMemory(int level);
        static long checkZramUsage();

        WorkAfterDark();
        void start();
        void run();
        void pause();

    private:
        void killUnusedApplications();
        thread myThread;
        bool m_pauseFlag;
        bool m_killApplicationsFlag;
};

}

#endif //SYSTEM_COPY_THREAD