-- KEYS[1]  = evtKey
-- ARGV[1]  = evtTtlSeconds
-- ARGV[2]  = branchKey (string)
-- ARGV[3]  = countDelta (integer string, +1 or -1)
-- ARGV[4]  = centsDelta (integer string, may be "0")
-- ARGV[5..10] = rankKeyDay, amtKeyDay, rankKeyWeek, amtKeyWeek, rankKeyMonth, amtKeyMonth
-- ARGV[11..13] = ttlDaySeconds, ttlWeekSeconds, ttlMonthSeconds

local evtKey = KEYS[1]
local evtTtl = tonumber(ARGV[1])
local branchKey = ARGV[2]
local countDelta = tonumber(ARGV[3])
local centsDelta = tonumber(ARGV[4])

local rankKeys = { ARGV[5], ARGV[7], ARGV[9] }
local amtKeys  = { ARGV[6], ARGV[8], ARGV[10] }
local ttls     = { tonumber(ARGV[11]), tonumber(ARGV[12]), tonumber(ARGV[13]) }

if redis.call('SET', evtKey, '1', 'NX', 'EX', evtTtl) == false then
    return 0
end

for i = 1, 3 do
    local rankKey = rankKeys[i]
    local amtKey = amtKeys[i]
    local ttl = ttls[i]

    redis.call('ZINCRBY', rankKey, countDelta, branchKey)

    if centsDelta ~= 0 then
        redis.call('HINCRBY', amtKey, branchKey, centsDelta)
    end

    if redis.call('TTL', rankKey) == -1 then
        redis.call('EXPIRE', rankKey, ttl)
    end
    if redis.call('TTL', amtKey) == -1 then
        redis.call('EXPIRE', amtKey, ttl)
    end
end

return 1
